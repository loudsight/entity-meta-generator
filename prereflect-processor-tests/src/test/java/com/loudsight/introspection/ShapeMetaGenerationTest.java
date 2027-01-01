package com.loudsight.introspection;

import com.loudsight.introspection.fixtures.shapes.AccessorShapes;
import com.loudsight.introspection.fixtures.shapes.ArrayShapes;
import com.loudsight.introspection.fixtures.shapes.Outer;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Shapes that used to fail compilation; the fixtures compiling at all is half of the test. */
public class ShapeMetaGenerationTest {

    private static <T> Meta<T> metaOf(Class<T> type) {
        var meta = MetaRepository.getInstance().getMeta(type);
        assertNotNull(meta, "no Meta loaded for " + type.getName());
        return meta;
    }

    @Test
    public void arrayFieldsAndParametersRoundTrip() {
        var meta = metaOf(ArrayShapes.class);
        var numbers = new int[] {1, 2};
        var grid = new String[][] {{"a"}};

        var entity = meta.newInstance(Map.of("numbers", numbers, "grid", grid));

        assertArrayEquals(numbers, entity.getNumbers());
        assertArrayEquals(grid, entity.getGrid());
        assertEquals(int[].class, Objects.requireNonNull(meta.getFieldByName("numbers")).typeClass());
        assertEquals(String[][].class, Objects.requireNonNull(meta.getFieldByName("grid")).typeClass());
    }

    @Test
    public void fieldsWithoutGetXAreReadThroughWhatExists() {
        var meta = metaOf(AccessorShapes.class);

        var entity = meta.newInstance(Map.of("active", true, "visible", true, "open", "yes"));
        var map = meta.toMap(entity);

        assertEquals(true, map.get("active"));
        assertEquals(true, map.get("visible"));
        assertEquals("yes", map.get("open"));
        // private with no accessor: listed, but not readable
        assertNotNull(meta.getFieldByName("hidden"));
        assertNull(map.get("hidden"));
    }

    @Test
    public void nestedTypesGetAMetaUnderTheirBinaryName() {
        var nested = metaOf(Outer.Nested.class);
        var entity = nested.newInstance(Map.of("name", "n"));

        assertEquals("n", entity.getName());
        assertEquals("Nested", nested.getSimpleTypeName());
        assertEquals(Outer.Nested.class.getName(), nested.getTypeName());
        assertEquals(new Outer.Point(1, 2), metaOf(Outer.Point.class).newInstance(Map.of("x", 1, "y", 2)));
        assertEquals(Outer.Colour.GREEN, metaOf(Outer.Colour.class).newInstance(Map.of("name", "GREEN")));
    }
}
