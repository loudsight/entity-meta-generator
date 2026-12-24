package com.loudsight.introspection.fixtures.shapes;

import com.loudsight.introspection.annotation.Introspect;
import com.loudsight.introspection.annotation.RequiresScope;

import java.io.IOException;
import java.util.List;

/** A class with annotations and methods, including ones the metadata leaves out. */
@Introspect(clazz = Annotated.class)
@Annotated.Tags(value = {"a", "b"}, type = String.class, level = Annotated.Level.HIGH, weight = 2L)
public class Annotated {

    public enum Level {
        HIGH
    }

    public @interface Tags {
        String[] value();

        Class<?> type();

        Level level();

        long weight();
    }

    @RequiresScope("greetings:read")
    public List<String> greet(String name, int times) {
        return List.of(name.repeat(times));
    }

    public int count(int[] values) {
        return values.length;
    }

    public <T> List<T> generic() {
        return List.of();
    }

    public void risky() throws IOException {
        throw new IOException("never listed");
    }

    public void wildcard(List<?> values) {
        // left out: a wildcard cannot be represented
    }

    @Override
    public String toString() {
        return "Annotated";
    }

    void packagePrivate() {
        // left out: not public
    }
}
