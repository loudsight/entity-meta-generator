package com.loudsight.introspection.serialization.transform;

import com.loudsight.introspection.serialization.IntrospectedTransform;
import com.loudsight.introspection.serialization.IntrospectedType;

import java.util.Iterator;
import java.util.List;

public final class DoubleIntrospectedTransform extends IntrospectedTransform<Double> {

    private static final class DoubleEntityTransformHolder {
        private static final DoubleIntrospectedTransform INSTANCE = new DoubleIntrospectedTransform();
    }
    // global access point
    public static DoubleIntrospectedTransform getInstance() {
        return DoubleIntrospectedTransform.DoubleEntityTransformHolder.INSTANCE;
    }
    private DoubleIntrospectedTransform() {
        super(IntrospectedType.DOUBLE, Double.class);
    }


    @Override public void serializeEntity( Double entity, List<Byte> bytes) {
        bytes.add(IntrospectedType.DOUBLE.getCode());
        writeLong(Double.doubleToRawLongBits(entity), bytes);
    }

    @Override public Double  deserializeEntity(Iterator<Byte> bytes) {
        var doubleBits = readLong(bytes);

        return Double.longBitsToDouble(doubleBits);
    }
}