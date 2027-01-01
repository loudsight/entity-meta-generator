package com.loudsight.introspection.processor;


import com.loudsight.introspection.processor.model.IntrospectedAnnotationInfo;
import com.loudsight.introspection.processor.model.IntrospectedConstructorInfo;
import com.loudsight.introspection.processor.model.IntrospectedMethodInfo;
import com.loudsight.introspection.processor.model.IntrospectedTypeInfo;
import com.loudsight.introspection.processor.model.IntrospectedVariableInfo;
import org.jspecify.annotations.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MetaInfo {

    private final String typeName;
    private final String simpleTypeName;
    private final int typeParameterCount;
    private final boolean isEnum;
    private final boolean isRecord;
    private final List<IntrospectedVariableInfo> fields;
    private final  List<IntrospectedConstructorInfo> constructors;
    private final List<IntrospectedAnnotationInfo> annotations;
    private final List<IntrospectedTypeInfo> typeHierarchy;
//    private final List<IntrospectedMethodInfo> methods;
    private final Map<String, IntrospectedMethodInfo> methodMap;

    public MetaInfo (String typeName,
              String simpleTypeName,
              int typeParameterCount,
              boolean isEnum,
              boolean isRecord,
                     List<IntrospectedVariableInfo> fields,
              List<IntrospectedConstructorInfo> constructors,
              List<IntrospectedAnnotationInfo> annotations,
              List<IntrospectedTypeInfo> typeHierarchy,
              List<IntrospectedMethodInfo> methods) {
        this.typeName = typeName;
        this.simpleTypeName = simpleTypeName;
        this.typeParameterCount = typeParameterCount;
        this.isEnum = isEnum;
        this.isRecord = isRecord;
        this.fields = List.copyOf(fields);
        this.constructors = List.copyOf(constructors);
        this.annotations = List.copyOf(annotations);
        this.typeHierarchy = List.copyOf(typeHierarchy);
//        this.methods = methods;
        methodMap =
//        get() {
//            val sortedEntityMethodInfos: List<IntrospectedMethodInfo> = ArrayList(EntityMethodInfos)
//                .sortedBy { obj: IntrospectedMethodInfo -> obj.name }
                methods.stream().collect(Collectors.toUnmodifiableMap(IntrospectedMethodInfo::name, it -> it));
    }
    /** The top-level name the generated classes are built on: {@code Outer$Inner} for a nested type. */
    public String baseName() {
        return typeName.substring(typeName.lastIndexOf('.') + 1);
    }

    /** How source code in the same package names the type: {@code Outer.Inner} for a nested type. */
    public String sourceName() {
        var baseName = baseName();
        return baseName.equals(simpleTypeName) ? simpleTypeName : baseName.replace('$', '.');
    }

    public String getPackageName() {
        var lastDotIndex = typeName.lastIndexOf('.');
        return typeName.substring(0, lastDotIndex);
    }

    public String typeName() {
        return typeName;
    }
    public List<IntrospectedVariableInfo> fields() {
        return fields;
    }

    public List<IntrospectedVariableInfo> getSortedVariableInfos() {
        return fields
                .stream()
                .sorted((o1, o2) -> o1.getName().compareTo(o2.getName())).collect(Collectors.toList());
    }

    private Map<String, IntrospectedVariableInfo> getFieldMap() {
        return fields.stream().collect(
                Collectors.toMap(IntrospectedVariableInfo::getName, it -> it)
        );
    }

    @Nullable IntrospectedVariableInfo getFieldByName(String name) {
        return getFieldMap().get(name);
    }

    public Map<String, IntrospectedMethodInfo> getMethodMap() {
        return Collections.unmodifiableMap(methodMap);
    }

    public String simpleTypeName() {
        return simpleTypeName;
    }

    public int typeParameterCount() {
        return typeParameterCount;
    }

    public boolean isEnum() {
        return isEnum;
    }
    public boolean isRecord() {
        return isRecord;
    }

    public List<IntrospectedConstructorInfo> constructors() {
        return constructors;
    }

    public List<IntrospectedAnnotationInfo> annotations() {
        return annotations;
    }

    public List<IntrospectedTypeInfo> typeHierarchy() {
        return typeHierarchy;
    }
//
//    fun getMethod(methodName: String): IntrospectedMethodInfo {
//        return methodMap[methodName]!!
//    }
//
//    fun <T : Any> getRelationships(meta: MetaInfo, entity: T): Map<String?, Any?> {
//        TODO("Not yet implemented")
//    }

}