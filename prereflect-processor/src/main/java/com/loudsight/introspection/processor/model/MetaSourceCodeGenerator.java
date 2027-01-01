package com.loudsight.introspection.processor.model;

import com.loudsight.introspection.model.IntrospectedAnnotation;
import com.loudsight.introspection.model.IntrospectedConstructor;
import com.loudsight.introspection.model.IntrospectedField;
import com.loudsight.introspection.model.IntrospectedParameter;
import com.loudsight.introspection.DefaultMeta;
import com.loudsight.introspection.IntrospectedInstantiator;
import com.loudsight.introspection.processor.MetaInfo;
import com.loudsight.introspection.processor.writter.ClassMembers;
import com.loudsight.useful.helper.ClassHelper;
import com.squareup.javapoet.ArrayTypeName;
import com.squareup.javapoet.ClassName;
import com.squareup.javapoet.CodeBlock;
import com.squareup.javapoet.FieldSpec;
import com.squareup.javapoet.MethodSpec;
import com.squareup.javapoet.ParameterizedTypeName;
import com.squareup.javapoet.TypeName;
import com.squareup.javapoet.TypeSpec;
import com.squareup.javapoet.WildcardTypeName;
import org.jspecify.annotations.Nullable;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;

import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.Locale;

@SuppressFBWarnings(
        value = {"FORMAT_STRING_MANIPULATION", "VA_FORMAT_STRING_USES_NEWLINE"},
        justification = "This is a compile-time source-code emitter. Every String.format call here "
                + "builds generated Java text from javac-derived identifiers (type names, field "
                + "names), never from runtime or attacker input, so there is no format-string "
                + "injection surface. The literal \\n line breaks are intentional: generated "
                + "sources must use LF regardless of the build platform, which %n would not "
                + "guarantee.")
public class MetaSourceCodeGenerator {
    //    private static final LoggingHelper LOGGER = LoggingHelper.wrap(ApiScanner.class);
    private static final Map<String, String> typeConversions = new HashMap<>();

    static {
        typeConversions.put("Int", "Integer");
    }
    private final MetaInfo metaInfo;
    private final ClassName pojoClassType;
    private final TypeName pojoType;
    private final ClassName metaClassType;
    private final TypeSpec.Builder metaClassBuilder;

    private final @Nullable ClassMembers members;

    public MetaSourceCodeGenerator(MetaInfo metaInfo) throws IOException {
        this(metaInfo, null);
    }

    /**
     * @param metaInfo the introspected type
     * @param members its method and annotation metadata, or null to leave both empty
     */
    public MetaSourceCodeGenerator(MetaInfo metaInfo, @Nullable ClassMembers members) throws IOException {
        this.metaInfo = metaInfo;
        this.members = members;
        var names = metaInfo.sourceName().split("\\.", -1);
        this.pojoClassType = ClassName.get(metaInfo.getPackageName(), names[0],
                Arrays.copyOfRange(names, 1, names.length));
        this.pojoType = parameterizeWithWildcards(pojoClassType, metaInfo.typeParameterCount());
        this.metaClassType = ClassName.get(metaInfo.getPackageName(), metaInfo.baseName() + "Meta");

        this.metaClassBuilder = TypeSpec
                .classBuilder(metaInfo.baseName() + "Meta")
                .superclass(ParameterizedTypeName.get(ClassName.get(DefaultMeta.class), pojoType))
            .addModifiers(Modifier.PUBLIC);
    }

    private static TypeName parameterizeWithWildcards(ClassName className, int typeParameterCount) {
        if (typeParameterCount == 0) {
            return className;
        }
        var typeArguments = new TypeName[typeParameterCount];
        Arrays.fill(typeArguments, WildcardTypeName.subtypeOf(Object.class));
        return ParameterizedTypeName.get(className, typeArguments);
    }

//    class Builder {
//        private final String simpleTypeName;
//        private final String packageName;
//
//        private final TreeSet<String> imports = new TreeSet<>();
//                Builder(MetaInfo meta) {
//                    this.simpleTypeName = meta.getSimpleTypeName();
//                    this.packageName = meta.getTypeName().substring(0, meta.getTypeName().lastIndexOf('.'));
//                    this.generatedClassBuilder = FileSpec.builder(packageName, simpleTypeName);
//                    this.typeSpec = TypeSpec.objectBuilder("${simpleTypeName}Meta");
//                    this.typeClassName = new ClassName(packageName, simpleTypeName);
//                }


    //        void addTypeFields() {
//            typeSpec.addProperty(
//                PropertySpec.builder("typeName", String::class, KModifier.OVERRIDE)
//                    .getter(
//                        FunSpec.builder("get()").addStatement(
//                            "return \"${packageName}.${simpleTypeName}\""
//                        ).build()
//                    ).build())
//                .addProperty(
//                    PropertySpec.builder("typeClass", KClass::class.asTypeName().parameterizedBy(typeClassName), KModifier.OVERRIDE)
//                        .getter(
//                            FunSpec.builder("get()").addStatement(
//                                "return ${simpleTypeName}::class"
//                            ).build()
//                        ).build())
//                .addProperty(
//                    PropertySpec.builder("simpleTypeName", String::class, KModifier.OVERRIDE)
//                        .getter(
//                            FunSpec.builder("get()").addStatement(
//                                "return \"$simpleTypeName\""
//                            ).build()
//                        ).build())
//                .build()
//        }
//
    private void addConstructors() {
        var constructors = new ArrayList<String>();


        metaInfo.constructors().forEach(constructorInfo -> {
            var constructorParameters = new ArrayList<String>();
            var constructorArgsCode = new ArrayList<String>();
            List<IntrospectedVariableInfo> constructorParameterInfo = constructorInfo.entityParameterInfos();

            IntStream.range(0, constructorParameterInfo.size()).forEach(i -> {
                var constructorParameter = constructorParameterInfo.get(i);
                String parameterTypeName = constructorParameter.getType().getTypeName();
                String entityParameter = CodeBlock.builder().addStatement(
                        String.format(Locale.ROOT, "new $T(\"%s\", %s.class, $T.of())",
                                constructorParameter.getName(),
                                parameterTypeName
                        ),
                        IntrospectedParameter.class,
                        List.class
                ).build().toString().replace(";", "").trim();
                constructorParameters.add(entityParameter);
                String statement;
                if (hasTypeArguments(constructorParameter.getType().getType())) {
                    statement = CodeBlock.builder()
                            .add("$T.uncheckedCast(args[$L])", ClassHelper.class, i)
                            .build()
                            .toString();
                } else if ("Object".equals(parameterTypeName) || "java.lang.Object".equals(parameterTypeName)) {
                    statement = String.format(Locale.ROOT, "args[%d]", i);
                } else {
                    statement = String.format(Locale.ROOT, "(%s)args[%d]", parameterTypeName, i);
                }
                constructorArgsCode.add(statement);
            });
            var constructorType = metaInfo.typeParameterCount() == 0 ? "$T" : "$T<>";
            String constructorStr = String.format(Locale.ROOT, """
                                    new $T(
                                        $T.of(%s),
                                        args -> new %s(%s)
                                    )
                            """,
                    String.join(", ", constructorParameters),
                    constructorType,
                    String.join(",", constructorArgsCode));
            var constructor = CodeBlock.builder().addStatement(
                    constructorStr,
                    IntrospectedConstructor.class,
                    List.class,
                    pojoClassType
            );
            constructors.add(constructor.build().toString());
        });
        var constructorsInitializer = CodeBlock.builder().addStatement("$T.of(" +
                        String.join(",", constructors).replaceAll(";", "") +
                ")", List.class);

        // create the ParameterizedTypeName for List<IntrospectedField<MyClass, ?>>
        ParameterizedTypeName listType = ParameterizedTypeName.get(
                ClassName.get(List.class),
                ClassName.get(IntrospectedConstructor.class)
        );

        // create the FieldSpec for the fields field
        FieldSpec fieldsField = FieldSpec.builder(listType, "constructors")
                .addModifiers(Modifier.PRIVATE, Modifier.STATIC, Modifier.FINAL)
                .initializer(constructorsInitializer.build())
                .build();

        metaClassBuilder.addField(fieldsField);
    }

    private void addAnnotations() {
        // create the ParameterizedTypeName for List<IntrospectedField<MyClass, ?>>
        ParameterizedTypeName listType = ParameterizedTypeName.get(
                ClassName.get(List.class),
                ClassName.get(IntrospectedAnnotation.class)
        );

        // create the FieldSpec for the fields field
        FieldSpec fieldsField = FieldSpec.builder(listType, "annotations")
                .addModifiers(Modifier.PRIVATE, Modifier.STATIC, Modifier.FINAL)
                .initializer(members == null ? CodeBlock.of("$T.of()", List.class) : members.annotations())
                .build();

        metaClassBuilder.addField(fieldsField);

//            typeSpec.addProperty(
//                PropertySpec.builder("annotations", List::class.asTypeName().plusParameter(IntrospectedAnnotation::class.asTypeName()), KModifier.OVERRIDE)
//                    .getter(
//                        FunSpec.builder("get()").addStatement(
//                            "return listOf()"
//                        ).build()
//                    ).build())
//                .build()
    }

//        void addMethods() {
//            var methodsSource = MutableList(meta.methods.size)  { idx ->
//                var argsSource = mutableListOf<String>()
//                var paramsSource = mutableListOf<String>()
//                var method = meta.methods[idx]
//                method.parameters.forEachIndexed { i, p ->
//                    argsSource.add("params[$i] as ${p.type}")
//
//                    var type: String = getKClassFromType(p.type)
//
//                    paramsSource.add(
//                        "IntrospectedParameter(\"${p.name}\", $type)"
//                    )
//                }
//                var returnType: String = getKClassFromType(method.returnType)
//
//                """
//                    |    IntrospectedMethod("${method.name}",
//                    |        listOf(${paramsSource.joinToString(",")}),
//                    |        $returnType, listOf(), object : IntrospectedMethod.Invoker<$simpleTypeName, ${method.returnType}> {
//                    |        override fun apply(instance: $simpleTypeName, vararg params: Any?): ${method.returnType}? {
//                    |            return instance.${method.name}(${argsSource.joinToString(",")})
//                    |        }
//                    |    })
//                    |""".trimMargin()
//            }
//
//            typeSpec.addProperty(
//                PropertySpec.builder("methods", List::class.asTypeName().plusParameter(IntrospectedMethod::class.asTypeName().parameterizedBy(
//                    typeClassName, WildcardTypeName.producerOf(Any::class))), KModifier.OVERRIDE)
//                    .getter(
//                        FunSpec.builder("get()").addStatement(
//                            """
//                                return listOf(
//                                 /*${methodsSource.joinToString(",")}*/
//                                )
//                            """.trimIndent()
//                        ).build()
//                    ).build())
//                .build()
//        }
//
//        private String getKClassFromType(IntrospectedTypeInfo type) {
//            if (type.isGeneric()) {
//                return "${type.typeName}::class as KClass<${type}>";
//            } else {
//                return "${type}::class";
//            }
//        }

    private void addFields() {
        // create the ParameterizedTypeName for List<IntrospectedField<MyClass, ?>>
        ParameterizedTypeName listType = ParameterizedTypeName.get(
                ClassName.get(List.class),
                ParameterizedTypeName.get(
                        ClassName.get(IntrospectedField.class),
                        pojoType,
                        WildcardTypeName.subtypeOf(Object.class)
                )
        );

        // create the FieldSpec for the fields field

            var fieldList = metaInfo.fields().stream().map(it -> {
                FieldSpec fieldField = newEntityFieldSpec(it);
                metaClassBuilder.addField(fieldField);

                return it.getName();
            }).collect(Collectors.joining(", "));


        FieldSpec fieldsField = FieldSpec.builder(listType, "_fields")
                .addModifiers(Modifier.PRIVATE, Modifier.STATIC, Modifier.FINAL)
                .initializer(String.format(Locale.ROOT, "java.util.List.of(%s)", fieldList
                        )
                )
                .build();
        metaClassBuilder.addField(fieldsField);
    }

    TypeName entityVariableInfoToParameterizedTypeName(IntrospectedTypeInfo info) {

        if (info.getType() != null && info.getType().getKind() == TypeKind.ARRAY) {
            return typeNameWithWildcards(info.getType());
        }
        if (info.isObject()) {
            TypeMirror typeMirror = info.getType();

            if (isGeneric(typeMirror)) {
                return typeNameWithWildcards(typeMirror);
            }

            return TypeName.get(typeMirror);
        } else {
            String type = getType(info);
            ClassName className = ClassName.bestGuess(type);

            return className.box();
        }

    }

        private static TypeName typeNameWithWildcards(TypeMirror typeMirror) {
            return switch (typeMirror) {
                case DeclaredType declaredType -> {
                    var rawType = ClassName.get((TypeElement) declaredType.asElement());
                    var typeArguments = declaredType.getTypeArguments().stream()
                            .map(MetaSourceCodeGenerator::typeNameWithWildcards)
                            .toArray(TypeName[]::new);
                    yield typeArguments.length == 0
                            ? rawType
                            : ParameterizedTypeName.get(rawType, typeArguments);
                }
                case ArrayType arrayType -> ArrayTypeName.of(typeNameWithWildcards(arrayType.getComponentType()));
                case TypeVariable ignored -> WildcardTypeName.subtypeOf(Object.class);
                default -> TypeName.get(typeMirror);
            };
        }

        public static boolean isGeneric(TypeMirror typeMirror) {
            if (typeMirror.getKind() == TypeKind.DECLARED) {
                DeclaredType declaredType = (DeclaredType) typeMirror;
                for (TypeMirror typeArgument : declaredType.getTypeArguments()) {
                    if (typeArgument.getKind() == TypeKind.TYPEVAR) {
                        return true;
                    }
                }
            }
            return false;
        }

        private static boolean hasTypeArguments(TypeMirror typeMirror) {
            return typeMirror instanceof DeclaredType declaredType && !declaredType.getTypeArguments().isEmpty();
        }

    TypeName entityVariableInfoToParameterizedTypeNameWithoutGenericParams(IntrospectedTypeInfo info) {

        if (info.isObject()) {
            TypeMirror typeMirror = info.getType();

//            if (isGeneric(typeMirror)) {
//                System.out.println();
//            }

            return TypeName.get(typeMirror);
        } else {
            String type = getType(info);
            ClassName className = ClassName.bestGuess(type);

            return className.box();
        }

    }

    private static String getType(IntrospectedTypeInfo info) {
        String type = info.getTypeName();
        type = typeConversions.getOrDefault(type, type);
        type = "java.lang." + type;
        return type;
    }

    private String generateEntityAnnotations(Collection<IntrospectedAnnotationInfo> annotations) {
        return annotations.stream().map(entityAnnotation -> {
                    return CodeBlock.builder().addStatement(
                            String.format(Locale.ROOT, """
                                      new $T(
                                        "%s"
                                        // todo - process value
                                      )
                                    """.stripIndent()
                                    , entityAnnotation.getName()),
                            IntrospectedAnnotation.class).build().toString().replaceAll(";", "");
        }).collect(Collectors.joining(", "));
    }

    private FieldSpec newEntityFieldSpec(IntrospectedVariableInfo info) {
        TypeName genericType = entityVariableInfoToParameterizedTypeName(info.getType());
        ParameterizedTypeName fieldType = ParameterizedTypeName.get(
                ClassName.get(IntrospectedField.class),
                pojoType,
                genericType
        );
        var annotations = generateEntityAnnotations(info.getAnnotations());

        var methodMap = metaInfo.getMethodMap();
        String setter = "(entity, value) -> { }";
        String setterName = metaInfo.isRecord()? info.getName() : getSetterName(info);

        if (!metaInfo.isRecord() && methodMap.containsKey(setterName)) {
            setter = String.format(Locale.ROOT, "(entity, value) -> { entity.%s(value); }", setterName);
        } else if (info.getWriteStatement() != null) {
            setter = "(entity, value) -> { " + info.getWriteStatement() + "; }";
        }
        var read = info.getReadExpression() != null ? info.getReadExpression()
                : "entity." + (metaInfo.isRecord() ? info.getName() : getGetterName(info)) + "()";

        return FieldSpec.builder(fieldType, info.getName())
                .addModifiers(Modifier.PUBLIC, Modifier.STATIC, Modifier.FINAL)
                .initializer(
                        String.format(Locale.ROOT, """
                                                    new $T(
                                                        "%s",
                                                        $T.uncheckedCast(%s.class),
                                                        %s, // isEnum,
                                                        %s, // isCollection,
                                                        java.util.List.of(%s),
                                                         entity -> %s,
                                                    %s
                                                    )

                                        """.stripIndent(),
                                info.getName(),
                                info.getType().getTypeName(),
                                String.valueOf(info.isEnum()).toLowerCase(Locale.ROOT),
                                String.valueOf(info.isCollection()).toLowerCase(Locale.ROOT),
                                annotations,
                                read,
                                setter),
                        fieldType,
                        ClassHelper.class
                )
                .build();
    }

    private String getSetterName(IntrospectedVariableInfo info) {
        var name = info.getType().isBoolean() ? info.getName().replaceFirst("^is", "") : info.getName();
        return "set" + capitaliize(name);
    }

    private String capitaliize(String input) {
        if (input == null || input.isEmpty()) {
            return input; // Return the input as it is if it is null or empty
        }

        // Convert the first character to uppercase and concatenate it with the rest of the string
        return input.substring(0, 1).toUpperCase(Locale.ROOT) + input.substring(1);

    }

    private String getGetterName(IntrospectedVariableInfo info) {
        if (info.getType().isBoolean()) {
            return info.getName();
        } else {
            return "get" + capitaliize(info.getName());
        }
    }

    void addNewInstanceMethod() {
        ParameterizedTypeName fieldMapType = ParameterizedTypeName.get(
                ClassName.get(Map.class),
                ClassName.get(String.class),
                WildcardTypeName.subtypeOf(Object.class)
        );
        CodeBlock body;

        if (metaInfo.isEnum()) {
            body = CodeBlock.builder()
                    .addStatement("Object name = fieldMap.get($S)", "name")
                    .beginControlFlow("if (!(name instanceof String))")
                    .addStatement("throw new $T($S + (name == null ? $S + fieldMap.keySet() "
                                    + ": $S + name.getClass().getTypeName()))",
                            ClassCastException.class,
                            "newInstance: the enum " + metaInfo.sourceName() + " needs a String under the key \"name\", ",
                            "but the map has the keys ", "but it holds a ")
                    .endControlFlow()
                    .addStatement("return $L.valueOf((String) name)", metaInfo.sourceName())
                    .build();
        } else {
            body = CodeBlock.builder()
                    .addStatement("return $T.getInstance().invoke(constructors, getFieldAsMap(), fieldMap)",
                            IntrospectedInstantiator.class)
                    .build();
        }

        var newInstanceMethod = MethodSpec.methodBuilder("newInstance")
                .addAnnotation(Override.class)
                .addModifiers(Modifier.PUBLIC)
                .addParameter(
                        fieldMapType,
                        "fieldMap"
                )
                .addCode(body)
                .returns(pojoType)
                .build();
        metaClassBuilder.addMethod(newInstanceMethod);
    }

    /** Adds the method factories and returns the expression listing what they build. */
    private CodeBlock addMethods() {
        var factories = members == null ? List.<MethodSpec>of() : members.methodFactories(pojoType);
        if (factories.isEmpty()) {
            return CodeBlock.of("$T.emptyList()", Collections.class);
        }
        metaClassBuilder.addMethods(factories);
        return CodeBlock.of("$T.of($L)", List.class, factories.stream()
                .map(it -> it.name + "()")
                .collect(Collectors.joining(", ")));
    }

    private void addConstructor() {
        var methods = addMethods();
        var constructor = MethodSpec.constructorBuilder()
                .addModifiers(Modifier.PRIVATE)
                .addStatement(String.format(Locale.ROOT, """
                                super(
                                %sSchema.getInstance(),
                                            $T.uncheckedCast(${sourceName}.class),
                                            _fields,
                                            constructors,
                                            annotations,
                                            $L
                                );
                                    """.replace("${sourceName}", metaInfo.sourceName()),
                        metaInfo.baseName().replace("$", "$$")
                    ), ClassHelper.class, methods).build();
        metaClassBuilder.addMethod(constructor);
    }

    public TypeSpec.Builder generateMetaClass(MetaInfo meta) throws IOException {

        addSingletonInstance();
        addFields();
        addConstructors();
        addAnnotations();
        addNewInstanceMethod();
        addConstructor();

        return metaClassBuilder;
    }

    private void addSingletonInstance() {
        // Create the LazyHolder class
        TypeSpec lazyHolderClass = TypeSpec.classBuilder("LazyHolder")
                .addModifiers(Modifier.PRIVATE, Modifier.STATIC)
                .addField(FieldSpec.builder(metaClassType, "INSTANCE", Modifier.STATIC, Modifier.FINAL)
                        .initializer("new $T()", metaClassType)
                        .build())
                .build();

        metaClassBuilder.addType(lazyHolderClass)
                .addMethod(MethodSpec
                        .methodBuilder("getInstance")
                        .addModifiers(Modifier.PUBLIC, Modifier.STATIC)
                        .returns(metaClassType)
                        .addStatement("return LazyHolder.INSTANCE")
                        .build());
    }
}
