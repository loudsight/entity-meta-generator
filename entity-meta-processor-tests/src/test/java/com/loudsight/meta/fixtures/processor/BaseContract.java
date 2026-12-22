package com.loudsight.meta.fixtures.processor;

import com.loudsight.meta.annotation.RequiresScope;

/** Generic parent, to show that inherited type arguments are substituted. */
public interface BaseContract<T> {
    @RequiresScope("base:read")
    T find(String id);
}
