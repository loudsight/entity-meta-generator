package com.loudsight.introspection.serialization.transform;

import com.loudsight.introspection.serialization.IntrospectedTransform;
import com.loudsight.introspection.serialization.IntrospectedType;

import java.util.Iterator;
import java.util.List;

public final class IntegerIntrospectedTransform extends IntrospectedTransform<Integer> {

    private static final class IntEntityTransformHolder {
        private static final IntegerIntrospectedTransform INSTANCE = new IntegerIntrospectedTransform();
    }
    // global access point
    public static IntegerIntrospectedTransform getInstance() {
        return IntegerIntrospectedTransform.IntEntityTransformHolder.INSTANCE;
    }
    private IntegerIntrospectedTransform() {
        super(IntrospectedType.INTEGER, Integer.class);
    }


    @Override public void serializeEntity( Integer entity, List<Byte> bytes) {
        bytes.add(IntrospectedType.INTEGER.getCode());
        writeInt(entity, bytes);
    }

    @Override public Integer  deserializeEntity(Iterator<Byte> bytes) {
        return readInt(bytes);
    }
}