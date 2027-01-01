package com.loudsight.introspection.processor.writter;

import com.loudsight.introspection.DefaultMeta;
import com.loudsight.introspection.Schema;
import com.loudsight.introspection.annotation.RequiresScope;
import com.loudsight.introspection.model.IntrospectedAnnotation;
import com.loudsight.introspection.model.IntrospectedMethod;
import com.loudsight.introspection.model.IntrospectedParameter;
import com.loudsight.introspection.model.IntrospectedTypeRef;
import com.loudsight.introspection.processor.exceptions.ClassGenerationException;
import com.squareup.javapoet.AnnotationSpec;
import com.squareup.javapoet.ClassName;
import com.squareup.javapoet.CodeBlock;
import com.squareup.javapoet.JavaFile;
import com.squareup.javapoet.MethodSpec;
import com.squareup.javapoet.ParameterizedTypeName;
import com.squareup.javapoet.TypeName;
import com.squareup.javapoet.TypeSpec;
import com.squareup.javapoet.WildcardTypeName;
import org.jspecify.annotations.Nullable;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.NestingKind;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Types;
import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Writes the {@code <X>Meta} class of an {@code @Introspect} interface: its method metadata and
 * one direct-call invoker per method. No {@code <X>Schema} is written, because an interface has no
 * stored shape. Anything the metadata cannot represent exactly fails the compilation.
 */
public final class InterfaceMetaWriter {

    record Signature(ExecutableElement method, ExecutableType type) {
    }

    private final ProcessingEnvironment processingEnv;
    private final Types types;

    public InterfaceMetaWriter(ProcessingEnvironment processingEnv) {
        this.processingEnv = processingEnv;
        this.types = processingEnv.getTypeUtils();
    }

    public void generateMetaClass(TypeElement contract) {
        if (contract.getNestingKind() != NestingKind.TOP_LEVEL) {
            throw new ClassGenerationException("@Introspect interfaces must be top-level types");
        }
        if (!contract.getTypeParameters().isEmpty()) {
            throw new ClassGenerationException("@Introspect interfaces cannot be generic");
        }
        String packageName = processingEnv.getElementUtils().getPackageOf(contract).getQualifiedName().toString();
        var javaFile = JavaFile.builder(packageName, buildClass(contract, packageName)).build();
        try {
            var file = processingEnv.getFiler().createSourceFile(contract.getQualifiedName() + "Meta", contract);
            try (Writer writer = file.openWriter()) {
                javaFile.writeTo(writer);
            }
        } catch (IOException e) {
            throw new ClassGenerationException(e);
        }
    }

    private TypeSpec buildClass(TypeElement contract, String packageName) {
        String simpleName = contract.getSimpleName().toString();
        var contractType = ClassName.get(contract);
        var metaType = ClassName.get(packageName, simpleName + "Meta");
        var methodType = ParameterizedTypeName.get(
                ClassName.get(IntrospectedMethod.class), contractType, WildcardTypeName.subtypeOf(Object.class));

        var builder = TypeSpec.classBuilder(metaType)
                .addModifiers(Modifier.PUBLIC, Modifier.FINAL)
                .addAnnotation(AnnotationSpec.builder(SuppressWarnings.class)
                        .addMember("value", "$S", "unchecked")
                        .build())
                .superclass(ParameterizedTypeName.get(ClassName.get(DefaultMeta.class), contractType))
                .addType(TypeSpec.classBuilder("LazyHolder")
                        .addModifiers(Modifier.PRIVATE, Modifier.STATIC)
                        .addField(metaType, "INSTANCE", Modifier.STATIC, Modifier.FINAL)
                        .addStaticBlock(CodeBlock.of("INSTANCE = new $T();\n", metaType))
                        .build())
                .addMethod(MethodSpec.methodBuilder("getInstance")
                        .addModifiers(Modifier.PUBLIC, Modifier.STATIC)
                        .returns(metaType)
                        .addStatement("return LazyHolder.INSTANCE")
                        .build());

        // One factory method per contract method keeps each IntrospectedMethod's type inference separate.
        var factories = new ArrayList<CodeBlock>();
        for (Signature signature : contractMethods(contract)) {
            String factory = "method" + factories.size();
            builder.addMethod(MethodSpec.methodBuilder(factory)
                    .addModifiers(Modifier.PRIVATE, Modifier.STATIC)
                    .returns(methodType)
                    .addStatement("return $L", entityMethod(signature))
                    .build());
            factories.add(CodeBlock.of("$L()", factory));
        }

        builder.addMethod(MethodSpec.constructorBuilder()
                .addModifiers(Modifier.PRIVATE)
                .addStatement("super(new $T($S, $S, $S, false, false, $T.of(), $T.of()),\n"
                                + "$T.class, $T.of(), $T.of(), $T.of(),\n$T.of($L))",
                        Schema.class, contract.getQualifiedName().toString(), packageName, simpleName,
                        List.class, List.class,
                        contractType, List.class, List.class, List.class,
                        List.class, CodeBlock.join(factories, ",\n"))
                .build());

        builder.addMethod(MethodSpec.methodBuilder("newInstance")
                .addAnnotation(Override.class)
                .addModifiers(Modifier.PUBLIC)
                .returns(contractType)
                .addParameter(ParameterizedTypeName.get(ClassName.get(Map.class), ClassName.get(String.class),
                        WildcardTypeName.subtypeOf(Object.class)), "fieldMap")
                .addStatement("throw new $T($S)", UnsupportedOperationException.class,
                        simpleName + " is an interface and cannot be instantiated")
                .build());
        return builder.build();
    }

    /** The interface's own and inherited instance methods, in a stable order. */
    private List<Signature> contractMethods(TypeElement contract) {
        var bySignature = new TreeMap<String, Signature>();
        var declaredType = (DeclaredType) contract.asType();
        for (ExecutableElement method
                : ElementFilter.methodsIn(processingEnv.getElementUtils().getAllMembers(contract))) {
            var owner = (TypeElement) Objects.requireNonNull(method.getEnclosingElement());
            if (method.getModifiers().contains(Modifier.STATIC)
                    || method.getModifiers().contains(Modifier.PRIVATE)
                    || owner.getKind() != ElementKind.INTERFACE) {
                continue;
            }
            var type = (ExecutableType) types.asMemberOf(declaredType, method);
            validate(method, type);
            var signature = new Signature(method, type);
            String key = method.getSimpleName() + "(" + type.getParameterTypes().stream()
                    .map(it -> types.erasure(it).toString())
                    .reduce("", (left, right) -> left + right + ";") + ")";
            var other = bySignature.putIfAbsent(key, signature);
            if (other != null) {
                if (!Objects.equals(scopeOf(other.method()), scopeOf(method))) {
                    throw new ClassGenerationException("Method " + method.getSimpleName()
                            + " is inherited with different @RequiresScope values; redeclare it");
                }
                if (types.isSubtype(types.erasure(type.getReturnType()),
                        types.erasure(other.type().getReturnType()))) {
                    bySignature.put(key, signature);
                }
            }
        }
        return new ArrayList<>(bySignature.values());
    }

    private static @Nullable String scopeOf(ExecutableElement method) {
        var scope = method.getAnnotation(RequiresScope.class);
        return scope == null ? null : scope.value();
    }

    private void validate(ExecutableElement method, ExecutableType type) {
        String name = method.getSimpleName().toString();
        if (!method.getTypeParameters().isEmpty()) {
            throw new ClassGenerationException("Method " + name + " cannot be generic");
        }
        for (TypeMirror thrown : type.getThrownTypes()) {
            if (!isUnchecked(thrown)) {
                throw new ClassGenerationException(
                        "Method " + name + " cannot throw the checked exception " + thrown);
            }
        }
        var scope = scopeOf(method);
        if (scope != null && scope.isBlank()) {
            throw new ClassGenerationException("Method " + name + " has a blank @RequiresScope");
        }
        validateType(name, type.getReturnType());
        type.getParameterTypes().forEach(it -> validateType(name, it));
    }

    private boolean isUnchecked(TypeMirror thrown) {
        var elements = processingEnv.getElementUtils();
        return types.isSubtype(thrown, elements.getTypeElement(RuntimeException.class.getName()).asType())
                || types.isSubtype(thrown, elements.getTypeElement(Error.class.getName()).asType());
    }

    private void validateType(String methodName, TypeMirror type) {
        TypeKind kind = type.getKind();
        if (kind.isPrimitive() || kind == TypeKind.VOID) {
            return;
        }
        if (kind == TypeKind.ARRAY) {
            TypeMirror component = ((ArrayType) type).getComponentType();
            if (component instanceof DeclaredType declared && !declared.getTypeArguments().isEmpty()) {
                throw unsupported(methodName, type);
            }
            validateType(methodName, component);
        } else if (kind == TypeKind.DECLARED) {
            ((DeclaredType) type).getTypeArguments().forEach(it -> validateType(methodName, it));
        } else {
            // wildcards, type variables and unresolved types
            throw unsupported(methodName, type);
        }
    }

    private static ClassGenerationException unsupported(String methodName, TypeMirror type) {
        return new ClassGenerationException("Method " + methodName + " uses the unsupported type " + type);
    }

    private CodeBlock entityMethod(Signature signature) {
        String scope = scopeOf(signature.method());
        CodeBlock annotations = scope == null
                ? CodeBlock.of("$T.of()", List.class)
                : CodeBlock.of("$T.of(new $T($S, new $T.AnnotationValue($S, $S)))",
                        List.class, IntrospectedAnnotation.class, RequiresScope.class.getName(),
                        IntrospectedAnnotation.class, "value", scope);
        return entityMethod(signature, annotations);
    }

    /** The expression building one IntrospectedMethod, carrying the given annotation list. */
    CodeBlock entityMethod(Signature signature, CodeBlock annotations) {
        ExecutableElement method = signature.method();
        ExecutableType type = signature.type();
        String name = method.getSimpleName().toString();

        var parameters = new ArrayList<CodeBlock>();
        var arguments = new ArrayList<CodeBlock>();
        List<? extends VariableElement> declared = method.getParameters();
        for (int i = 0; i < declared.size(); i++) {
            TypeMirror parameterType = type.getParameterTypes().get(i);
            parameters.add(CodeBlock.of("new $T($S, $T.class, $T.of(), $L)",
                    IntrospectedParameter.class, declared.get(i).getSimpleName().toString(),
                    rawType(parameterType), List.class, typeRef(parameterType)));
            var cast = TypeName.get(parameterType);
            // casting to Object is redundant, which javac reports in a build with -Xlint
            arguments.add(TypeName.OBJECT.equals(cast.withoutAnnotations())
                    ? CodeBlock.of("params[$L]", i)
                    : CodeBlock.of("($T) params[$L]", cast, i));
        }

        CodeBlock call = CodeBlock.of("instance.$L($L)", name, CodeBlock.join(arguments, ", "));
        CodeBlock invoker = type.getReturnType().getKind() == TypeKind.VOID
                ? CodeBlock.of("(instance, params) -> {\n$>$L;\nreturn null;\n$<}", call)
                : CodeBlock.of("(instance, params) -> $L", call);

        return CodeBlock.of("new $T<>($S,\n$T.of($L),\n$T.class,\n$L,\n$L,\n$L)",
                IntrospectedMethod.class, name,
                List.class, CodeBlock.join(parameters, ", "),
                rawType(type.getReturnType()),
                annotations,
                invoker,
                typeRef(type.getReturnType()));
    }

    /** The class literal type: erased, and without type annotations. */
    private TypeName rawType(TypeMirror type) {
        TypeName name = TypeName.get(types.erasure(type));
        return name instanceof ParameterizedTypeName parameterized ? parameterized.rawType : name.withoutAnnotations();
    }

    private CodeBlock typeRef(TypeMirror type) {
        if (type instanceof DeclaredType declared && !declared.getTypeArguments().isEmpty()) {
            var arguments = declared.getTypeArguments().stream().map(this::typeRef).toList();
            return CodeBlock.of("new $T($T.class, $T.of($L))",
                    IntrospectedTypeRef.class, rawType(type), List.class, CodeBlock.join(arguments, ", "));
        }
        return CodeBlock.of("$T.of($T.class)", IntrospectedTypeRef.class, rawType(type));
    }
}
