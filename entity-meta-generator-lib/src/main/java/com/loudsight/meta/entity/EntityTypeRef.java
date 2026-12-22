package com.loudsight.meta.entity;

import java.util.List;
import java.util.stream.Collectors;

/**
 * A type with its generic type arguments, such as {@code List<String>}.
 * @param rawType the erased class
 * @param typeArguments the type arguments; empty for a non-generic (or raw) type
 */
public record EntityTypeRef(Class<?> rawType, List<EntityTypeRef> typeArguments) {

    // Canonical constructor - defensively copies the type arguments.
    public EntityTypeRef {
        typeArguments = List.copyOf(typeArguments);
    }

    /**
     * A type without type arguments.
     * @param rawType the class
     * @return the type reference
     */
    public static EntityTypeRef of(Class<?> rawType) {
        return new EntityTypeRef(rawType, List.of());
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
                .map(EntityTypeRef::typeName)
                .collect(Collectors.joining(",", rawType.getCanonicalName() + "<", ">"));
    }
}
