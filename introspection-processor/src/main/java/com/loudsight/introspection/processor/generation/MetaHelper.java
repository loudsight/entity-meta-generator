package com.loudsight.introspection.processor.generation;

import com.loudsight.introspection.Meta;

import java.util.Optional;

@FunctionalInterface
public interface MetaHelper {
    <T> Optional<Meta<T>> getMeta(Object classOrName);
}
