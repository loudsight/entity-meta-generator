package com.loudsight.introspection.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

import com.loudsight.introspection.annotation.Id;

/**
 * Class representing an annotation on an entity.
 */
public class IntrospectedAnnotation {
    /**
     * Gets the properties of this annotation.
     * @return map of annotation properties
     */
    public Map<String, AnnotationValue> getProperties() {
        return Collections.unmodifiableMap(properties);
    }

    /**
     * Class representing a value of an annotation property.
     */
    public static class AnnotationValue {
        @Id
        private final String name;

        private final Object value;

        /**
         * Constructs an AnnotationValue.
         * @param name the property name
         * @param value the property value
         */
        public AnnotationValue(String name, Object value) {
            this.name = name;
            this.value = value;
        }

        /**
         * Gets the property value.
         * @return the value
         */
        public Object getValue() {
            return value;
        }
    }


    /**
     * The annotation name.
     */
    @Id
    private final String name;
    /**
     * The annotation properties.
     */
    private final Map<String, AnnotationValue> properties;

    /**
     * Constructs an IntrospectedAnnotation.
     * @param name the annotation name
     * @param annotationValues the annotation values
     */
    public IntrospectedAnnotation(String name, AnnotationValue... annotationValues) {
        this.name = name;
        properties = Arrays.stream(annotationValues)
                .collect(Collectors.toUnmodifiableMap(it -> it.name, it -> it));
    }

    /**
     * Gets the annotation name.
     * @return the annotation name
     */
    public String getName() {
        return name;
    }
}