package com.loudsight.introspection.fixtures.processor;

import com.loudsight.introspection.annotation.RequiresScope;

/** Generic parent, to show that inherited type arguments are substituted. */
public interface BaseContract<T> {
    @RequiresScope("base:read")
    T find(String id);
}
