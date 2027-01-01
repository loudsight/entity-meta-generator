package com.loudsight.introspection.processor.writter;

import com.loudsight.introspection.model.IntrospectedAnnotation;
import com.loudsight.introspection.model.IntrospectedMethod;
import com.squareup.javapoet.AnnotationSpec;
import com.squareup.javapoet.ClassName;
import com.squareup.javapoet.CodeBlock;
import com.squareup.javapoet.MethodSpec;
import com.squareup.javapoet.ParameterizedTypeName;
import com.squareup.javapoet.TypeName;
import com.squareup.javapoet.WildcardTypeName;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;

/**
 * The method and annotation metadata of an {@code @Introspect} class, record or enum: its public
 * instance methods, except those of {@code java.*} types and overrides of {@code Object}'s. Unlike
 * an interface, a class is not a contract, so a method that the metadata cannot represent is left
 * out instead of failing the compilation.
 */
public final class ClassMembers {
    private final Elements elements;
    private final Types types;
    private final TypeElement type;
    private final InterfaceMetaWriter methodWriter;

    public ClassMembers(ProcessingEnvironment processingEnv, TypeElement type) {
        this.elements = processingEnv.getElementUtils();
        this.types = processingEnv.getTypeUtils();
        this.type = type;
        this.methodWriter = new InterfaceMetaWriter(processingEnv);
    }

    /** The expression listing the type's own annotations. */
    public CodeBlock annotations() {
        return annotationList(type.getAnnotationMirrors());
    }

    /**
     * One factory per method, named {@code method0}, {@code method1}, and so on.
     * @param owner the type argument of the generated Meta class
     * @return the factories, in a stable order
     */
    public List<MethodSpec> methodFactories(TypeName owner) {
        var methodType = ParameterizedTypeName.get(
                ClassName.get(IntrospectedMethod.class), owner, WildcardTypeName.subtypeOf(Object.class));
        var factories = new ArrayList<MethodSpec>();
        for (var signature : signatures()) {
            factories.add(MethodSpec.methodBuilder("method" + factories.size())
                    .addAnnotation(AnnotationSpec.builder(SuppressWarnings.class)
                            .addMember("value", "{$S, $S, $S, $S, $S}",
                                    "unchecked", "rawtypes", "cast", "deprecation", "removal")
                            .build())
                    .addModifiers(Modifier.PRIVATE, Modifier.STATIC)
                    .returns(methodType)
                    .addStatement("return $L", methodWriter.entityMethod(
                            signature, annotationList(signature.method().getAnnotationMirrors())))
                    .build());
        }
        return factories;
    }

    private Iterable<InterfaceMetaWriter.Signature> signatures() {
        var bySignature = new TreeMap<String, InterfaceMetaWriter.Signature>();
        var declaredType = (DeclaredType) type.asType();
        for (ExecutableElement method : ElementFilter.methodsIn(elements.getAllMembers(type))) {
            if (!isListed(method)) {
                continue;
            }
            var methodType = (ExecutableType) types.asMemberOf(declaredType, method);
            if (isRepresentable(method, methodType)) {
                String key = method.getSimpleName() + "(" + methodType.getParameterTypes().stream()
                        .map(it -> types.erasure(it).toString())
                        .reduce("", (left, right) -> left + right + ";") + ")";
                bySignature.putIfAbsent(key, new InterfaceMetaWriter.Signature(method, methodType));
            }
        }
        return bySignature.values();
    }

    private boolean isListed(ExecutableElement method) {
        var owner = ((TypeElement) Objects.requireNonNull(method.getEnclosingElement())).getQualifiedName().toString();
        if (!method.getModifiers().contains(Modifier.PUBLIC)
                || method.getModifiers().contains(Modifier.STATIC)
                || owner.startsWith("java.") || owner.startsWith("kotlin.")) {
            return false;
        }
        var object = elements.getTypeElement(Object.class.getName());
        return ElementFilter.methodsIn(object.getEnclosedElements()).stream()
                .noneMatch(it -> elements.overrides(method, it, type));
    }

    private boolean isRepresentable(ExecutableElement method, ExecutableType methodType) {
        return method.getTypeParameters().isEmpty()
                && methodType.getThrownTypes().stream().allMatch(this::isUnchecked)
                && isUsable(methodType.getReturnType())
                && methodType.getParameterTypes().stream().allMatch(this::isUsable);
    }

    private boolean isUnchecked(TypeMirror thrown) {
        return types.isSubtype(thrown, elements.getTypeElement(RuntimeException.class.getName()).asType())
                || types.isSubtype(thrown, elements.getTypeElement(Error.class.getName()).asType());
    }

    /** Whether the generated class can name the type: no wildcards or type variables, and visible. */
    private boolean isUsable(TypeMirror mirror) {
        if (mirror.getKind().isPrimitive() || mirror.getKind() == TypeKind.VOID) {
            return true;
        }
        if (mirror instanceof ArrayType array) {
            var component = array.getComponentType();
            boolean generic = component instanceof DeclaredType declared && !declared.getTypeArguments().isEmpty();
            return !generic && isUsable(component);
        }
        return mirror instanceof DeclaredType declared && mirror.getKind() == TypeKind.DECLARED
                && isVisible(declared.asElement())
                && declared.getTypeArguments().stream().allMatch(this::isUsable);
    }

    private boolean isVisible(Element element) {
        boolean samePackage = elements.getPackageOf(element).equals(elements.getPackageOf(type));
        for (var it = element; it instanceof TypeElement; it = it.getEnclosingElement()) {
            if (it.getModifiers().contains(Modifier.PRIVATE)
                    || (!samePackage && !it.getModifiers().contains(Modifier.PUBLIC))) {
                return false;
            }
        }
        return true;
    }

    private CodeBlock annotationList(List<? extends AnnotationMirror> mirrors) {
        return listOf(mirrors.stream().map(this::annotation).toList());
    }

    private CodeBlock annotation(AnnotationMirror mirror) {
        var name = ((TypeElement) mirror.getAnnotationType().asElement()).getQualifiedName().toString();
        var arguments = new ArrayList<CodeBlock>();
        arguments.add(CodeBlock.of("$S", name));
        mirror.getElementValues().forEach((key, value) -> arguments.add(CodeBlock.of(
                "new $T.AnnotationValue($S, $L)",
                IntrospectedAnnotation.class, key.getSimpleName().toString(), literal(value.getValue()))));
        return CodeBlock.of("new $T($L)", IntrospectedAnnotation.class, CodeBlock.join(arguments, ", "));
    }

    /**
     * An annotation value as source. Classes and enum constants become their names, so that the
     * metadata never needs a class that only the compiler had.
     */
    private CodeBlock literal(Object value) {
        return switch (value) {
            case String text -> CodeBlock.of("$S", text);
            case TypeMirror mirror -> CodeBlock.of("$S", typeName(mirror));
            case VariableElement constant -> CodeBlock.of("$S", constant.getSimpleName().toString());
            case AnnotationMirror nested -> annotation(nested);
            case List<?> values -> listOf(values.stream()
                    .map(it -> literal(((AnnotationValue) it).getValue()))
                    .toList());
            case Character character -> CodeBlock.of("(char) $L", (int) character.charValue());
            case Byte number -> CodeBlock.of("(byte) $L", number);
            case Short number -> CodeBlock.of("(short) $L", number);
            case Long number -> CodeBlock.of("$T.valueOf($S)", Long.class, number.toString());
            case Float number -> CodeBlock.of("$T.valueOf($S)", Float.class, number.toString());
            case Double number -> CodeBlock.of("$T.valueOf($S)", Double.class, number.toString());
            default -> CodeBlock.of("$L", value);
        };
    }

    private String typeName(TypeMirror mirror) {
        var erasure = types.erasure(mirror);
        if (erasure instanceof DeclaredType declared
                && declared.asElement().getKind() != ElementKind.OTHER) {
            return elements.getBinaryName((TypeElement) declared.asElement()).toString();
        }
        return erasure.toString();
    }

    private static CodeBlock listOf(List<CodeBlock> items) {
        return CodeBlock.of("$T.of($L)", List.class, CodeBlock.join(items, ",\n"));
    }
}
