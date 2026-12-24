package com.loudsight.introspection.processor.model;

import com.loudsight.introspection.annotation.Id;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;

public class IntrospectedAnnotationInfo {
    public record AnnotationValue(@Id String name, Object value){}

    private final Map<String, AnnotationValue> properties;
    private final String name;

    public IntrospectedAnnotationInfo(String name, AnnotationValue... annotationValues) {
        this.name = name;
        this.properties = Arrays.stream(annotationValues).collect(Collectors.toUnmodifiableMap(AnnotationValue::name, it -> it));
    }
    public Map<String, AnnotationValue> getProperties() {
        return Collections.unmodifiableMap(properties);
    }

    public String getName() {
        return name;
    }

}