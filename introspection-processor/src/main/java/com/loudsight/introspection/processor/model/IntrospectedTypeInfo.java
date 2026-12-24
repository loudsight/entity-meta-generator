package com.loudsight.introspection.processor.model;

import javax.lang.model.type.TypeMirror;

public class IntrospectedTypeInfo {
    private final String typeName;

    private final boolean isObject;
    private final boolean isBoolean;

    TypeMirror typeMirror;
    private final String str;


    public IntrospectedTypeInfo(String typeName, TypeMirror typeMirror) { // for primitive types
        this(typeName, false, typeMirror);
    }

    public IntrospectedTypeInfo(String typeName, boolean isObject, TypeMirror typeMirror) {
        this.typeName = typeName;
        this.isObject = isObject;
        this.typeMirror = typeMirror;
        this.str = typeName;
        this.isBoolean = "boolean".equals(typeName)
                || "Boolean".equals(typeName)
                || "java.lang.Boolean".equals(typeName);
    }


    @Override
    public String toString() {
        return str;
    }
//
//    boolean isGeneric() {
//        return !genericArguments.isEmpty();
//    }

    public String getTypeName() {
        return typeName;
    }

    public boolean isObject() {
        return isObject;
    }

    public TypeMirror getType() {
        return typeMirror;
    }

    public boolean isBoolean() {
        return isBoolean;
    }
}