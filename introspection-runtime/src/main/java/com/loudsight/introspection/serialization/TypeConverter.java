package com.loudsight.introspection.serialization;


@FunctionalInterface
public interface TypeConverter<T, F> {
    T convert(F from);
}