package com.loudsight.introspection.fixtures.shapes;

import com.loudsight.introspection.annotation.Introspect;
import org.jspecify.annotations.Nullable;

public class Outer {

    @Introspect(clazz = Nested.class)
    public static class Nested {
        private @Nullable String name;

        public @Nullable String getName() {
            return name;
        }

        public void setName(@Nullable String name) {
            this.name = name;
        }
    }

    @Introspect(clazz = Point.class)
    public record Point(int x, int y) {
    }

    @Introspect(clazz = Colour.class)
    public enum Colour {
        RED, GREEN
    }
}
