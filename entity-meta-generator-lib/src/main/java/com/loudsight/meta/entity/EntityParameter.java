package com.loudsight.meta.entity;

import java.util.List;

/**
 * Record representing a parameter of a method.
 * @param name the parameter name
 * @param parameterType the parameter type class
 * @param annotations the annotations on this parameter
 * @param genericType the parameter type with its type arguments
 */
public record EntityParameter(
        String name,
        Class<?> parameterType,
        List<EntityAnnotation> annotations,
        EntityTypeRef genericType
) {
    // Canonical constructor - defensively copies annotations.
    public EntityParameter {
        annotations = List.copyOf(annotations);
    }

    /**
     * Constructs an EntityParameter whose type has no type arguments.
     * @param name the parameter name
     * @param parameterType the parameter type class
     * @param annotations the annotations on this parameter
     */
    public EntityParameter(
            String name,
            Class<?> parameterType,
            List<EntityAnnotation> annotations
    ) {
        this(name, parameterType, annotations, EntityTypeRef.of(parameterType));
    }

    /**
     * Constructs an EntityParameter with default empty annotations.
     * @param name the parameter name
     * @param parameterType the parameter type class
     */
    public EntityParameter(
            String name,
            Class<?> parameterType
    ) {
        this(name, parameterType, List.of());
    }
}
