package com.loudsight.introspection.serialization.transform;

import com.loudsight.introspection.serialization.IntrospectedTransform;
import com.loudsight.introspection.serialization.IntrospectedType;

import java.util.Iterator;
import java.util.List;

public final class LongIntrospectedTransform extends IntrospectedTransform<Long> {

    private static final class LongEntityTransformHolder {
        private static final LongIntrospectedTransform INSTANCE = new LongIntrospectedTransform();
    }
    // global access point
    public static LongIntrospectedTransform getInstance() {
        return LongIntrospectedTransform.LongEntityTransformHolder.INSTANCE;
    }
    private LongIntrospectedTransform() {
        super(IntrospectedType.LONG, Long.class);
    }


    @Override public void serializeEntity( Long entity, List<Byte> bytes) {
        bytes.add(IntrospectedType.LONG.getCode());
        writeLong(entity, bytes);
    }

    @Override public Long  deserializeEntity(Iterator<Byte> bytes) {
        return readLong(bytes);
    }
}
