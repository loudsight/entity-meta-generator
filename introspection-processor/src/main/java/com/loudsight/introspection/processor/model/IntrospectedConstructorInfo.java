package com.loudsight.introspection.processor.model;

import java.util.List;

public record IntrospectedConstructorInfo(
        List<IntrospectedVariableInfo> entityParameterInfos
) {
    public IntrospectedConstructorInfo {
        entityParameterInfos = List.copyOf(entityParameterInfos);
    }
}