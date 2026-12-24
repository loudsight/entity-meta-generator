package com.loudsight.introspection.processor.model;

import java.util.List;

public record IntrospectedMethodInfo(
    String name,
    List<IntrospectedVariableInfo> parameters,
    IntrospectedTypeInfo returnType,
    List<IntrospectedAnnotationInfo> annotations
){
    public IntrospectedMethodInfo {
        parameters = List.copyOf(parameters);
        annotations = List.copyOf(annotations);
    }
}