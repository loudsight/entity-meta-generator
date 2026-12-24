package com.loudsight.meta.fixtures.shapes;

import com.loudsight.meta.annotation.Introspect;

/** {@code @Introspect} without {@code clazz}; the other fixtures name it. */
@Introspect
public record Defaulted(String name) {

    @Introspect
    public enum Size {
        SMALL
    }
}
