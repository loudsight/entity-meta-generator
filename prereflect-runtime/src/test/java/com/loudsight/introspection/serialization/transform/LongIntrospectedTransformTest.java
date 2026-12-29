package com.loudsight.introspection.serialization.transform;


import java.util.ArrayList;


// All test cases live in the abstract NumberIntrospectedTransformTest base class; PMD can't see
// inherited @Test methods, so it misreads this concrete fixture as a test class with no test cases.
@SuppressWarnings("PMD.TestClassWithoutTestCases")
public class LongIntrospectedTransformTest extends NumberIntrospectedTransformTest<Long> {

    LongIntrospectedTransformTest() {
        super(new Long[]{-1L, 0L, 10L, Long.MAX_VALUE, Long.MIN_VALUE});
    }


    @Override
    protected Iterable<Byte> serializeValue(Long entity) {
        ArrayList<Byte> bytes = new ArrayList<>();
        LongIntrospectedTransform.getInstance().serializeValue(entity, bytes);

        return bytes;
    }

    @Override
    protected Long deserializeValue(Iterable<Byte> bytes) {
        return LongIntrospectedTransform.getInstance().deserializeValue(bytes.iterator());
    }
}
