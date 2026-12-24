package com.loudsight.introspection.fixtures.shapes;

import com.loudsight.introspection.annotation.Introspect;

public class Outer {

    @Introspect(clazz = Nested.class)
    public static class Nested {
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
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
