package com.loudsight.introspection.fixtures.shapes;

import com.loudsight.introspection.annotation.Introspect;

/** An interface with {@code clazz} left out. */
@Introspect
public interface DefaultedContract {
    String greet(String name);
}
