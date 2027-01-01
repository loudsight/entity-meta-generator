package com.loudsight.introspection.fixtures.processor;

import com.loudsight.introspection.annotation.Introspect;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

@Introspect(clazz = GenericType.class)
public class GenericType<T> {

    private @Nullable Class<Integer> klazz;

    public @Nullable Class<Integer> getKlazz() {
        return klazz;
    }

    public void setKlazz(@Nullable Class<Integer> klazz) {
        this.klazz = klazz;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(klazz);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof GenericType<?> genericType) {
            return Objects.equals(genericType.klazz, klazz);
        }
        return false;
    }
}
