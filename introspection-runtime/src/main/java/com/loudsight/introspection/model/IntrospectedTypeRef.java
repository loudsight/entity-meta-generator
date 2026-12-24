package com.loudsight.introspection.model;

import java.util.List;
import java.util.stream.Collectors;

/**
 * A type with its generic type arguments, such as {@code List<String>}.
 * @param rawType the erased class
 * @param typeArguments the type arguments; empty for a non-generic (or raw) type
 */
public record IntrospectedTypeRef(Class<?> rawType, List<IntrospectedTypeRef> typeArguments) {

    // Canonical constructor - defensively copies the type arguments.
    public IntrospectedTypeRef {
        typeArguments = List.copyOf(typeArguments);
    }

    /**
     * A type without type arguments.
     * @param rawType the class
     * @return the type reference
     */
    public static IntrospectedTypeRef of(Class<?> rawType) {
        return new IntrospectedTypeRef(rawType, List.of());
    }

    /**
     * Source-like name, for example {@code java.util.List<java.lang.String>}.
     * @return the type name including type arguments
     */
    public String typeName() {
        if (typeArguments.isEmpty()) {
            return rawType.getCanonicalName();
        }
        return typeArguments.stream()
                .map(IntrospectedTypeRef::typeName)
                .collect(Collectors.joining(",", rawType.getCanonicalName() + "<", ">"));
    }
}
