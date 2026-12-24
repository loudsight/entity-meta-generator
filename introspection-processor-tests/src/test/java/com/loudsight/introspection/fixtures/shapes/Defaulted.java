package com.loudsight.introspection.fixtures.shapes;

import com.loudsight.introspection.annotation.Introspect;

/** {@code @Introspect} without {@code clazz}; the other fixtures name it. */
@Introspect
public record Defaulted(String name) {

    @Introspect
    public enum Size {
        SMALL
    }
}
