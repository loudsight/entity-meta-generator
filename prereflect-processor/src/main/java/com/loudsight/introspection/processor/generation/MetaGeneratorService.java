package com.loudsight.introspection.processor.generation;

import com.loudsight.introspection.processor.MetaInfo;
import com.loudsight.introspection.processor.model.IntrospectedAnnotationInfo;
import com.loudsight.introspection.processor.model.IntrospectedConstructorInfo;
import com.loudsight.introspection.processor.model.IntrospectedMethodInfo;
import com.loudsight.introspection.processor.model.IntrospectedTypeInfo;
import com.loudsight.introspection.processor.model.IntrospectedVariableInfo;
import com.loudsight.introspection.processor.model.PrimitiveIntrospectedTypeInfo;
import com.loudsight.introspection.annotation.Transient;
import com.loudsight.useful.helper.ClassHelper;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.PrimitiveType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

public class MetaGeneratorService {

    private final Map<String, MetaInfo> classToMetaMap2 = new HashMap<>();
    private final Types types;
    private final Elements elementUtils;

    public MetaGeneratorService(Types types, Elements elementUtils) {
        this.types = types;
        this.elementUtils = elementUtils;
    }

    private MetaInfo primitiveMeta(TypeElement aClass) {
        var typeName = getQualifiedName(aClass);
        var entityFieldInfos = List.of(
                new IntrospectedVariableInfo(
                        "value",
                        new PrimitiveIntrospectedTypeInfo(typeName, aClass.asType()),
                        aClass,
                        false,
                        false,
                        List.of()
                )
        );
        return new MetaInfo(
                typeName,
                getSimpleName(aClass),
            aClass.getTypeParameters().size(),
                false,
                false,
                entityFieldInfos,
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
    }

    public MetaInfo getMetaInfo(TypeElement typeElement) {
        var qualifiedName = getQualifiedName(typeElement);
        return ClassHelper.uncheckedCast(classToMetaMap2.computeIfAbsent(qualifiedName, it -> generate(typeElement)));
    }

    private String getQualifiedName(TypeElement typeElement) {
        return typeElement.getQualifiedName().toString();
    }

    private String getSimpleName(TypeElement typeElement) {
        return typeElement.getSimpleName().toString();
    }

    private MetaInfo generate(TypeElement typeElement) {
        var typeName = getQualifiedName(typeElement);
        if (isSdClass(typeName)) {
            return primitiveMeta(typeElement);
        } else {
            var metas = generate(typeElement, new HashMap<>());
            return ClassHelper.uncheckedCast(
                    metas.get(typeName)
            );
        }
    }

    private Map<String, MetaInfo> generate(
            TypeElement typeElement,
            Map<String, MetaInfo> metas
    ) {
        var meta = generateMeta(typeElement);
        var typeName = getQualifiedName(typeElement);
        metas.put(typeName, meta);
        // .map { obj -> obj.typeName }
        meta.fields()
                .stream()
                // .map { obj -> obj.typeName }
                .filter(it -> !isSdClass(it.getType().getTypeName()))
                .filter(it -> !metas.containsKey(it.getType().getTypeName()))
                .map(IntrospectedVariableInfo::getTypeElement)
                .filter(Objects::nonNull)
                .forEach(it -> metas.put(getQualifiedName(it), generateMeta(it)));

//        meta.methods
//                .map { arrayList.of(*it.parameterType, it.returnType) }
//                .flatten()
//                .filter(!isSdClass(it) )
//                .filter(!metas.contains(it) )
//                .forEach {
//                    metas[it] = generateOneMeta(it)
//                }
        return metas;
    }

    private Boolean isSdClass(String typeName) {
        if (!typeName.contains(".")) {
            return false;
        }
        var packageName = ClassHelper.getPackageName(typeName);

        return packageName.startsWith("java.") ||
                packageName.startsWith("kotlin.");
    }

    private Boolean isObject(TypeElement type) {
        // Get the TypeElement for java.lang.Object
        var objectType = elementUtils.getTypeElement("java.lang.Object");

        return objectType.getQualifiedName().equals(type.getQualifiedName());
    }

    private MetaInfo generateMeta(TypeElement typeElement) {
        var typeName = getQualifiedName(typeElement);
        var simpleTypeName = getSimpleName(typeElement);

        Map<String, IntrospectedVariableInfo> fields = new HashMap<>();
        Map<String, IntrospectedMethodInfo> methods = new HashMap<>();
        List<IntrospectedConstructorInfo> constructors = new ArrayList<>();
        var typeAnnotations = getAnnotations(() -> new ArrayList<>(typeElement.getAnnotationMirrors()));
        var classHierarchy = getClassHierarchy(typeElement);
        var isObject = !classHierarchy.isEmpty();
        var classHierarchyInfo = classHierarchy
                .stream()
                .filter(it -> !isObject(it))
                .filter(it -> !it.getQualifiedName().toString().equals(typeName))
                // Class.forName (used by Meta.getTypeHierarchy() and MetaRepository) requires the
                // JVM binary name ($-separated for nested classes), not the canonical name
                // getQualifiedName() returns (dot-separated) - using the canonical name here
                // silently drops any nested-class ancestor from the hierarchy, since
                // Class.forName("pkg.Outer.Inner") throws ClassNotFoundException where
                // Class.forName("pkg.Outer$Inner") would have succeeded.
                .map(it -> new IntrospectedTypeInfo(getTypeName(elementUtils.getBinaryName(it).toString()), isObject, it.asType()))
                .toList();
        var isEnum = classHierarchy.stream().anyMatch(it -> getQualifiedName(it).equals(Enum.class.getName()));
        var isRecord = classHierarchy.stream().anyMatch(it -> getQualifiedName(it).equals(Record.class.getName()));

        classHierarchy
                .stream()
                .filter(it -> !isObjectOrAny(it))
                .filter(it -> !isSdClass(getQualifiedName(typeElement)))
                .filter(it -> !isEnum)
                .filter(it -> typeAnnotations.stream().noneMatch(an -> an.getName().equals(Transient.class.getName())))
                .forEach(k -> {
                    // constructors
                    ElementFilter.constructorsIn(k.getEnclosedElements())
                            .stream()
                            .filter(it -> typeElement.equals(it.getEnclosingElement()))
                            .forEach(constructor -> {
                                List<IntrospectedVariableInfo> parameters = constructor.getParameters()
                                        .stream()
                                        .map(this::processVariableElements)
                                        .toList();
                                constructors.add(new IntrospectedConstructorInfo(parameters));
                            });

                    // methods
                    ElementFilter.methodsIn(k.getEnclosedElements())
                            .stream()
                            .filter(method -> {
                                        var methodName = method.getSimpleName().toString();
                                        var declaringClassType = getDeclaringClassMethod(
                                                (TypeElement) Objects.requireNonNull(method.getEnclosingElement()),
                                                methodName
                                        );
                                        if (declaringClassType == null) {
                                            return false;
                                        }
                                        var declaringClass = getQualifiedName(declaringClassType);
                                        return !(declaringClass.startsWith("java.lang.") || declaringClass.startsWith("kotlin."));
                                    }
                            )
                            .forEach(method -> {
                                var parameters = method.getParameters()
                                        .stream()
                                        .filter(Objects::nonNull)
                                        .map(this::processVariableElements)
                                        .toList();
                                var methodAnnotations = getAnnotations(() -> new ArrayList<>(method.getAnnotationMirrors()));
                                var returnType = method.getReturnType();
                                IntrospectedTypeInfo returnTypeName;

                                if (returnType instanceof DeclaredType declaredReturnType) {
                                    returnTypeName = getEntityType(declaredReturnType);
                                } else {
                                    var arrayName = returnType instanceof ArrayType ? arrayTypeName(returnType) : null;
                                    returnTypeName = new PrimitiveIntrospectedTypeInfo(
                                            arrayName != null ? arrayName : getTypeName(returnType.getKind().name()),
                                            returnType);
                                }
                                var metaEntityMethodInfo = new IntrospectedMethodInfo(
                                        method.getSimpleName().toString(),
                                        parameters,
                                        returnTypeName,
                                        methodAnnotations
                                );
                                methods.put(
                                        metaEntityMethodInfo.name() + "(" +
                                                metaEntityMethodInfo.parameters()
                                                        .stream()
                                                        .map(it -> it.getType().getTypeName() + " " + it.getType().getTypeName())
                                                        .collect(Collectors.joining("_")) + ")",
                                        metaEntityMethodInfo
                                );
                            });

                    // fields
                    var declaredFields = ElementFilter.fieldsIn(k.getEnclosedElements())
                            .stream()
                            .filter(it -> !it.getModifiers().contains(Modifier.STATIC))
                            .toList();
                    declaredFields.stream().sorted(Comparator.comparing(a -> a.getSimpleName().toString()))
                            .forEach(variableElement -> {
                                var metaEntityFieldInfo = processVariableElements(variableElement);
                                String getterName = metaEntityFieldInfo.getName();
                                getterName = Character.toUpperCase(getterName.charAt(0)) + getterName.substring(1);
                                var getter = methods.get("get" + getterName + "()");

                                if (getter != null) {
                                    metaEntityFieldInfo = new IntrospectedVariableInfo(
                                            metaEntityFieldInfo.getName(),
                                            getter.returnType(),
                                            metaEntityFieldInfo.getTypeElement(),
                                            metaEntityFieldInfo.isEnum(),
                                            metaEntityFieldInfo.isCollection(),
                                            metaEntityFieldInfo.getAnnotations()
                                    );
                                }
                                fields.put(metaEntityFieldInfo.getName(),
                                        withAccess(metaEntityFieldInfo, typeElement, variableElement, isRecord));
                            });
                });

        return new MetaInfo(
                elementUtils.getBinaryName(typeElement).toString(),
                simpleTypeName,
            typeElement.getTypeParameters().size(),
                isEnum,
                isRecord,
                fields.values().stream().toList(),
                constructors,
                typeAnnotations,
                classHierarchyInfo,
                methods.values().stream().toList()
        );
    }

    private IntrospectedTypeInfo getEntityType(DeclaredType declaredType) {
        var typeElement = ((TypeElement) declaredType.asElement());
        var qualifiedTypeName = getQualifiedName(typeElement);
        var typeName = getTypeName(qualifiedTypeName);
        var classHierarchy = getClassHierarchy(typeElement);
        var isObject = !classHierarchy.stream().toList().isEmpty();

//        if ()

        return new IntrospectedTypeInfo(
                typeName,
//            declaredType.typeArguments
//                .mapNotNull {
//                it.accept(yy, false)
//            }
//                .map { getEntityType(it) }
//                .toList(),
                isObject,
                declaredType
        );
    }

    private IntrospectedVariableInfo processVariableElements(VariableElement variableElement) {
        var fieldName = variableElement.getSimpleName().toString();
        var annotations = getAnnotations(() -> new ArrayList<>(variableElement.getAnnotationMirrors()));
        TypeElement typeElement = null;
        IntrospectedTypeInfo type;

        var vType = variableElement.asType();
        if (vType instanceof DeclaredType variableElementType) {
            type = getEntityType(variableElementType);
            typeElement = (TypeElement) variableElementType.asElement();
        } else if (vType instanceof PrimitiveType primitiveType) {
            type = new PrimitiveIntrospectedTypeInfo(getTypeName(primitiveType.getKind().name()), primitiveType);
        } else {
            var arrayName = arrayTypeName(vType);
            if (arrayName == null) {
                throw new IllegalStateException("Unsupported type " + vType + " of " + fieldName
                        + ": only primitive, declared and array-of-those types are supported");
            }
            type = new PrimitiveIntrospectedTypeInfo(arrayName, vType);
        }
        //qualifiedName = getTypeName(qualifiedName)
        // var type = qualifiedName
        var classes = getClassHierarchy(typeElement);
        var isCollection = typeElement != null && (
                typeElement.getInterfaces().stream().anyMatch(it -> {
                    return getQualifiedName((TypeElement) ((DeclaredType) it).asElement()).equals(Collection.class.getName());
                }) ||
                classes.stream().anyMatch(it -> getQualifiedName(it).equals(Collection.class.getName()))
        );
        return new IntrospectedVariableInfo(
                fieldName,
                type,
                typeElement,
                classes.stream().anyMatch(it -> getQualifiedName(it).equals(Enum.class.getName())),
                isCollection,
                annotations
        );
    }

    /** The name of a primitive, declared or array type, e.g. {@code int[][]}; null for anything else. */
    private @Nullable String arrayTypeName(TypeMirror type) {
        if (type instanceof ArrayType arrayType) {
            var component = arrayTypeName(arrayType.getComponentType());
            return component == null ? null : component + "[]";
        }
        if (type instanceof DeclaredType declaredType) {
            return getTypeName(getQualifiedName((TypeElement) declaredType.asElement()));
        }
        return type.getKind().isPrimitive() ? type.getKind().name().toLowerCase(Locale.ROOT) : null;
    }

    /**
     * Picks how the generated code reads (and, without a setter, writes) a field: an accessor the
     * Meta class can call, else the field itself if it can see it, else nothing (reads are null).
     */
    private IntrospectedVariableInfo withAccess(IntrospectedVariableInfo info, TypeElement owner,
                                          VariableElement field, boolean isRecord) {
        var name = info.getName();
        if (isRecord) {
            return info.withAccess("entity." + name + "()", null);
        }
        var capitalised = name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
        var candidates = info.getType().isBoolean()
                ? List.of(name, "is" + capitalised, "get" + capitalised)
                : List.of("get" + capitalised);
        var accessors = ElementFilter.methodsIn(elementUtils.getAllMembers(owner))
                .stream()
                .filter(it -> it.getParameters().isEmpty() && it.getReturnType().getKind() != TypeKind.VOID)
                .filter(it -> isVisibleFrom(owner, it))
                .map(it -> it.getSimpleName().toString())
                .collect(Collectors.toSet());
        var accessor = candidates.stream().filter(accessors::contains).findFirst();
        if (accessor.isPresent()) {
            return info.withAccess("entity." + accessor.get() + "()", null);
        }
        if (!isVisibleFrom(owner, field)) {
            return info.withAccess("null", null);
        }
        // a setter method, when there is one, still takes precedence over this
        var write = field.getModifiers().contains(Modifier.FINAL) ? null : "entity." + name + " = value";
        return info.withAccess("entity." + name, write);
    }

    private boolean isVisibleFrom(TypeElement from, Element member) {
        if (member.getModifiers().contains(Modifier.PRIVATE)) {
            return false;
        }
        return member.getModifiers().contains(Modifier.PUBLIC)
                || elementUtils.getPackageOf(member).equals(elementUtils.getPackageOf(from));
    }

    private List<IntrospectedAnnotationInfo> getAnnotations(Supplier<List<AnnotationMirror>> annotationSupplier) {
        List<IntrospectedAnnotationInfo> annotations = new ArrayList<>();
        for (var declaredAnnotation : annotationSupplier.get()) {
            var name = getQualifiedName((TypeElement) declaredAnnotation.getAnnotationType().asElement());
            if ("kotlin.Metadata".equals(name)) {
                continue;
            }
            var annotationValues = declaredAnnotation.getElementValues()
                    .entrySet()
                    .stream()
//                .filter {
//                    it.name.startsWith(name)
//                }
                    .map(it -> {
                        return new IntrospectedAnnotationInfo.AnnotationValue(it.getKey().getSimpleName().toString(), it.getValue().getValue());
                    }).toList()
                    .toArray(new IntrospectedAnnotationInfo.AnnotationValue[0]);
            annotations.add(new IntrospectedAnnotationInfo(name, annotationValues));
        }
        return annotations;
    }

    //
//    private (T, Object) -> Unit <T> getSetter(methods: Map<String, IntrospectedMethodInfo>, field: Field){
//        var fieldName = field.name
//        if (field.type.isAssignableFrom(Boolean.class)) {
//            if (fieldName.startsWith("is")) {
//                fieldName = fieldName.replace("is", "")
//            }
//        }
//        var entityMethod = methods["set" + fieldName.replaceFirstChar { it.uppercaseChar() } + "(" + field.type.name + ")"]
//        return { entity: T, value: Object ->
//            try {
//                if (entityMethod == null) {
//                    field.isAccessible = true
//                    var fieldValue = field[entity]
//                    if (fieldValue is MutableCollection<*> && value is MutableCollection<*>) {
//                        fieldValue.addAll(ClassHelper.uncheckedCast(value))
//                    } else {
//                        field[entity] = value
//                    }
//                } else {
//                    entityMethod.invoke(entity, value)
//                }
//            } catch (e: Exception) {
//                ExceptionHelper.uncheckedThrow<RuntimeException>(e)
//            }
//        }
//    }
//
//
//    private T) -> Object <T> getGetter(methods: Map<String, IntrospectedMethodInfo>, field: Field): (entity{
//        var fieldName = field.name
//        var String  methodName = "get" + fieldName.replaceFirstChar { it.uppercaseChar() } + "()"
//        if (field.type.isAssignableFrom(Boolean.class)) {
//            if (fieldName.startsWith("is")) {
//                methodName = fieldName
//            }
//        }
//        var entityMethod = methods[methodName]
//        return if (entityMethod == null) {
//            { entity ->
//                var fieldValueGetter = FieldValueGetter(field)
//                fieldValueGetter.getFieldValue(entity)
//
//            }
//        } else {
//            { entity ->  entityMethod.invoke(entity) }
//
//        }
//    }
    private Boolean isObjectOrAny(TypeElement typeElement) {
        return Objects.equals(getQualifiedName(typeElement), "java.lang.Object") ||
                Objects.equals(getQualifiedName(typeElement), "kotlin.Any");
    }

    private List<TypeElement> getClassHierarchy(@Nullable TypeElement aClass) {
        var classes = new ArrayList<TypeElement>();

        if (aClass == null) {
            return classes;
        }
        classes.add(aClass);

        var typeElement = aClass.getSuperclass();

        if (typeElement instanceof DeclaredType declaredType) {
            classes.addAll(getClassHierarchy((TypeElement) declaredType.asElement()));
        }
        aClass.getInterfaces().forEach(it -> {
            classes.addAll(getClassHierarchy((TypeElement) ((DeclaredType) it).asElement()));
        });

        return classes;
    }

    private @Nullable TypeElement getDeclaringClassMethod(TypeElement theClass, String methodName) {
        TypeElement retClass = null;
        if (theClass.getKind() == ElementKind.CLASS) {
            var superClass = theClass.getSuperclass();
            if (superClass.getKind() != TypeKind.NONE) {
                retClass = getDeclaringClassMethod(
                        (TypeElement) ((DeclaredType) superClass).asElement(),
                        methodName);
            }
        }
        if (retClass == null) {
            for (var interfaceType : theClass.getInterfaces()) {
                retClass = getDeclaringClassMethod((TypeElement) ((DeclaredType) interfaceType).asElement(), methodName);
            }
        }
        if (retClass == null) {
            Collection<ExecutableElement> methods = ElementFilter.methodsIn(theClass.getEnclosedElements());
            for (var method : methods) {
                if (method.getSimpleName().toString().equals(methodName)) {
                    retClass = theClass;
                    break;
                }
            }
        }
        return retClass;
    }

    @SuppressFBWarnings(value = "IMPROPER_UNICODE",
            justification = "name is an ASCII Java type name produced by javac; Locale.ROOT "
                    + "case folding has no locale-dependent or length-changing behaviour here")
    private String getTypeName(String name) {
        var typeName = name;
        var pos = typeName.indexOf("java.util.");
        if (pos == 0 && typeName.indexOf('.', pos + "java.util.".length()) == -1) {
            typeName = name.replace("java.util.", "");
        }

        pos = typeName.indexOf("java.lang.");
        if (pos == 0 && typeName.indexOf('.', pos + "java.lang.".length()) == -1) {
            typeName = name.replace("java.lang.", "");
        }
        return switch (typeName.toUpperCase(Locale.ROOT)) {
            case "INT" -> "Integer";
            case "BOOLEAN" -> "Boolean";
            case "LONG" -> "Long";
            case "DOUBLE" -> "Double";
            case "FLOAT" -> "Float";
            case "VOID" -> "void";
            case "OBJECT" -> "Object";
            default -> typeName;
        };
    }

    public Types getTypes() {
        return types;
    }
}
