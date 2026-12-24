package com.loudsight.introspection;

import com.loudsight.introspection.fixtures.shapes.ArrayShapes;
import com.loudsight.introspection.fixtures.shapes.Defaulted;
import com.loudsight.introspection.fixtures.shapes.DefaultedContract;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code clazz} may be left out, and then means the annotated type. */
public class IntrospectClazzTest {

    @Test
    public void namedAndDefaultedFormsDescribeTheAnnotatedType() {
        var repository = MetaRepository.getInstance();

        assertEquals(ArrayShapes.class, repository.getMeta(ArrayShapes.class).getTypeClass());
        assertEquals(new Defaulted("a"), repository.getMeta(Defaulted.class).newInstance(Map.of("name", "a")));
        assertEquals(Defaulted.Size.SMALL,
                repository.getMeta(Defaulted.Size.class).newInstance(Map.of("name", "SMALL")));
        assertEquals("greet", repository.getMeta(DefaultedContract.class).getMethods().getFirst().name());
    }
}
