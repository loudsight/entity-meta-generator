package com.loudsight.introspection.serialization.transform;

import java.util.ArrayList;

// All test cases live in the abstract NumberIntrospectedTransformTest base class; PMD can't see
// inherited @Test methods, so it misreads this concrete fixture as a test class with no test cases.
@SuppressWarnings("PMD.TestClassWithoutTestCases")
public class IntegerIntrospectedTransformTest extends NumberIntrospectedTransformTest<Integer> {

    IntegerIntrospectedTransformTest() {
        super(new Integer[]{-1, 0, 10, Integer.MAX_VALUE, Integer.MIN_VALUE});
    }


    @Override
    protected Iterable<Byte> serializeValue(Integer entity) {
        var bytes = new ArrayList<Byte>();
        IntegerIntrospectedTransform.getInstance().serializeValue(entity, bytes);
        return bytes;
    }

    @Override
    protected Integer deserializeValue(Iterable<Byte> bytes) {
        return IntegerIntrospectedTransform.getInstance().deserializeValue(bytes.iterator());
    }
}
