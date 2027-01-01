package com.loudsight.introspection;

import com.loudsight.introspection.fixtures.shapes.AccessorShapes;
import com.loudsight.introspection.fixtures.shapes.Outer;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A wrong value type or key in {@code newInstance(Map)} says which one it was. */
public class NewInstanceErrorTest {

    private static void assertFails(Class<?> type, Map<?, ?> values, String... expected) {
        var meta = Objects.requireNonNull(MetaRepository.getInstance().getMeta(type));
        @SuppressWarnings("unchecked")
        var fields = (Map<String, ?>) values;
        var message = Objects.requireNonNull(
                assertThrows(ClassCastException.class, () -> meta.newInstance(fields)).getMessage());
        for (String part : expected) {
            assertTrue(message.contains(part), message);
        }
    }

    @Test
    public void wrongConstructorValueNamesTheParameter() {
        assertFails(Outer.Point.class, Map.of("x", "one", "y", 2),
                "parameter \"x\"", "java.lang.Integer", "java.lang.String");
    }

    @Test
    public void wrongSetterValueNamesTheField() {
        assertFails(AccessorShapes.class, Map.of("visible", "yes"),
                "field \"visible\"", "java.lang.Boolean", "java.lang.String");
    }

    @Test
    public void keyThatIsNotAStringIsNamed() {
        assertFails(AccessorShapes.class, Map.of(42, "x"), "map key 42", "java.lang.Integer");
    }

    @Test
    public void enumWrongValueOrKeyIsNamed() {
        assertFails(Outer.Colour.class, Map.of("name", 1), "key \"name\"", "java.lang.Integer");
        assertFails(Outer.Colour.class, Map.of("nmae", "RED"), "key \"name\"", "nmae");
    }
}
