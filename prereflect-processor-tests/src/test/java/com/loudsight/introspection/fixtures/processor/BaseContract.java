package com.loudsight.introspection.fixtures.processor;

import com.loudsight.introspection.annotation.RequiresScope;
import org.jspecify.annotations.Nullable;

/** Generic parent, to show that inherited type arguments are substituted. */
public interface BaseContract<T> {
    @RequiresScope("base:read")
    @Nullable T find(String id);
}
