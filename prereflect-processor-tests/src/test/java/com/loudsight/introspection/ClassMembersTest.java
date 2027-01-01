package com.loudsight.introspection;

import com.loudsight.introspection.model.IntrospectedMethod;
import com.loudsight.introspection.fixtures.shapes.Annotated;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code getMethods()} and {@code getAnnotations()} of a class. */
public class ClassMembersTest {

    private final Meta<Annotated> meta =
            Objects.requireNonNull(MetaRepository.getInstance().getMeta(Annotated.class));

    @Test
    public void listsPublicMethodsItCanRepresent() {
        var names = meta.getMethods().stream().map(IntrospectedMethod::name).sorted().toList();

        assertEquals(List.of("count", "greet"), names);
    }

    @Test
    public void invokesAMethodAndKnowsItsScope() {
        var greet = meta.getMethods().stream().filter(it -> "greet".equals(it.name())).findFirst().orElseThrow();

        assertEquals(List.of("hihi"), greet.invoke(new Annotated(), "hi", 2));
        assertEquals("greetings:read", greet.scope().orElseThrow());
    }

    @Test
    public void listsTheClassAnnotationsWithTheirValues() {
        var tags = meta.getAnnotations().stream()
                .filter(it -> it.getName().endsWith("Tags"))
                .findFirst()
                .orElseThrow()
                .getProperties();

        assertEquals(List.of("a", "b"), Objects.requireNonNull(tags.get("value")).getValue());
        assertEquals("java.lang.String", Objects.requireNonNull(tags.get("type")).getValue());
        assertEquals("HIGH", Objects.requireNonNull(tags.get("level")).getValue());
        assertEquals(2L, Objects.requireNonNull(tags.get("weight")).getValue());
    }
}
