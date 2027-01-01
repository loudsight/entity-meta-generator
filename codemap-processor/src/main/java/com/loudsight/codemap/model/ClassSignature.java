package com.loudsight.codemap.model;

import org.jspecify.annotations.Nullable;

import java.util.List;

public record ClassSignature(
        String packageName,
        String simpleName,
        String kind,
        @Nullable String superclass,
        List<String> interfaces,
        List<String> classAnnotations,
        @Nullable String javadocSummary,
        List<MethodSignature> methods,
        List<FieldSignature> constants) {

    public ClassSignature {
        interfaces = List.copyOf(interfaces);
        classAnnotations = List.copyOf(classAnnotations);
        methods = List.copyOf(methods);
        constants = List.copyOf(constants);
    }
}
