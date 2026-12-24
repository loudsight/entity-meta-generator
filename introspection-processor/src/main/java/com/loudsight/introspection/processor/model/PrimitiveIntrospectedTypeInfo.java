package com.loudsight.introspection.processor.model;

import javax.lang.model.type.TypeMirror;

public class PrimitiveIntrospectedTypeInfo extends IntrospectedTypeInfo {
    public PrimitiveIntrospectedTypeInfo(String typeName, TypeMirror type) {
        super(typeName, false, type);
    }
}
