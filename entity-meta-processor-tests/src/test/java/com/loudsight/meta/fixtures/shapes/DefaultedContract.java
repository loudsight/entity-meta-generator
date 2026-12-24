package com.loudsight.meta.fixtures.shapes;

import com.loudsight.meta.annotation.Introspect;

/** An interface with {@code clazz} left out. */
@Introspect
public interface DefaultedContract {
    String greet(String name);
}
