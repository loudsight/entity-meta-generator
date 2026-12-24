package com.loudsight.introspection.processor.model;

import javax.lang.model.element.TypeElement;
import java.util.Collection;
import java.util.List;

public class IntrospectedVariableInfo {
    private final String name;
    private final IntrospectedTypeInfo type;
    private final TypeElement typeElement;
    private final boolean isEnum;
    private final boolean isCollection;
    private final Collection<IntrospectedAnnotationInfo> annotations;
    private String readExpression;
    private String writeStatement;

    public IntrospectedVariableInfo(
            String name,
            IntrospectedTypeInfo type,
            TypeElement typeElement,
            boolean isEnum,
            boolean isCollection,
            Collection<IntrospectedAnnotationInfo> annotations
    ) {
        this.name = name;
        this.type = type;
        this.typeElement = typeElement;
        this.isEnum = isEnum;
        this.isCollection = isCollection;
        this.annotations = List.copyOf(annotations);
    }
//    public Boolean isNullable() {
//
//        return annotations.stream().anyMatch(it -> {
//            return it.getName().equals(Nullable.class.getName());
//        });
//    }

    /**
     * A copy that says how generated code accesses the field on a variable named {@code entity}.
     * @param read the expression reading the field
     * @param write the statement assigning {@code value}, or null to use the setter rule
     * @return the copy
     */
    public IntrospectedVariableInfo withAccess(String read, String write) {
        var copy = new IntrospectedVariableInfo(name, type, typeElement, isEnum, isCollection, annotations);
        copy.readExpression = read;
        copy.writeStatement = write;
        return copy;
    }

    public String getReadExpression() {
        return readExpression;
    }

    public String getWriteStatement() {
        return writeStatement;
    }

    public String getName() {
        return name;
    }

    public IntrospectedTypeInfo getType() {
        return type;
    }

    public TypeElement getTypeElement() {
        return typeElement;
    }

    public boolean isEnum() {
        return isEnum;
    }

    public boolean isCollection() {
        return isCollection;
    }

    public Collection<IntrospectedAnnotationInfo> getAnnotations() {
        return annotations;
    }
}