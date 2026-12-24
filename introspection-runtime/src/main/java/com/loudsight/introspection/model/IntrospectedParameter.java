package com.loudsight.introspection.model;

import java.util.List;

/**
 * Record representing a parameter of a method.
 * @param name the parameter name
 * @param parameterType the parameter type class
 * @param annotations the annotations on this parameter
 * @param genericType the parameter type with its type arguments
 */
public record IntrospectedParameter(
        String name,
        Class<?> parameterType,
        List<IntrospectedAnnotation> annotations,
        IntrospectedTypeRef genericType
) {
    // Canonical constructor - defensively copies annotations.
    public IntrospectedParameter {
        annotations = List.copyOf(annotations);
    }

    /**
     * Constructs an IntrospectedParameter whose type has no type arguments.
     * @param name the parameter name
     * @param parameterType the parameter type class
     * @param annotations the annotations on this parameter
     */
    public IntrospectedParameter(
            String name,
            Class<?> parameterType,
            List<IntrospectedAnnotation> annotations
    ) {
        this(name, parameterType, annotations, IntrospectedTypeRef.of(parameterType));
    }

    /**
     * Constructs an IntrospectedParameter with default empty annotations.
     * @param name the parameter name
     * @param parameterType the parameter type class
     */
    public IntrospectedParameter(
            String name,
            Class<?> parameterType
    ) {
        this(name, parameterType, List.of());
    }
}
