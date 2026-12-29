package com.loudsight.introspection.serialization.transform;

import org.junit.jupiter.api.Test;

import java.util.Iterator;

import static org.junit.jupiter.api.Assertions.assertEquals;

abstract class NumberIntrospectedTransformTest<T extends Number> {

    private final T[] expectations;
    protected NumberIntrospectedTransformTest(T[] expectations){
        this.expectations = expectations;
    }



    protected abstract Iterable<Byte> serializeEntity(T entity);

    protected abstract T deserializeEntity(Iterable<Byte> bytes);

    @Test
    public void testExpectations() {
        for (T expected : expectations) {
            testValue(expected);
        }
    }

    protected void testValue(T expected) {
        Iterable<Byte> bytes = serializeEntity(expected);
        Iterator<Byte> it = bytes.iterator();
        it.next();
        it.remove();
        // Single-use Iterable that always hands back the same, already-advanced iterator.
        T actual = deserializeEntity(() -> it);

        assertEquals(expected, actual);
    }
}
