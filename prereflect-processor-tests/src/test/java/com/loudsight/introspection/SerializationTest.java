package com.loudsight.introspection;

import com.loudsight.introspection.fixtures.processor.GenericType;
import com.loudsight.introspection.fixtures.processor.SimpleClass;
import com.loudsight.introspection.fixtures.processor.SimpleEnum;
import com.loudsight.introspection.serialization.IntrospectedTransform;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class SerializationTest {
    @Test
    public void testSimpleClass() {
        SimpleClass entity = new SimpleClass();
        entity.setI(30);
        entity.setS("John");
        byte[] bytes = IntrospectedTransform.serialize(entity);
        SimpleClass deserializedEntity = IntrospectedTransform.deserialize(bytes);

        assertEquals(entity, deserializedEntity);
    }

    @Test
    public void testSimpleEnum() {
        var one = SimpleEnum.ONE;
        byte[] bytes = IntrospectedTransform.serialize(one);
        SimpleEnum deserializedEntity = IntrospectedTransform.deserialize(bytes);

        assertEquals(SimpleEnum.ONE, deserializedEntity);
    }

    @Test
    public void testGenericClass() {
        var entity = new GenericType<Integer>();
        entity.setKlazz(Integer.class);
        byte[] bytes = IntrospectedTransform.serialize(entity);
        GenericType<?> deserializedEntity = IntrospectedTransform.deserialize(bytes);

        assertEquals(entity, deserializedEntity);
    }
}
