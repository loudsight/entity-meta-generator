package com.loudsight.introspection.serialization.transform;

import java.util.Iterator;
import java.util.List;

import com.loudsight.introspection.serialization.IntrospectedTransform;
import com.loudsight.introspection.serialization.IntrospectedType;

/**
 * IntrospectedTransform implementation for Byte types.
 */
public final class ByteIntrospectedTransform extends IntrospectedTransform<Byte> {

    /**
     * Holder for singleton instance.
     */
    private static final class ByteEntityTransformHolder {
        private static final ByteIntrospectedTransform INSTANCE = new ByteIntrospectedTransform();
    }
    /**
     * Returns singleton instance of ByteIntrospectedTransform.
     * @return the singleton instance
     */
    public static ByteIntrospectedTransform getInstance() {
        return ByteIntrospectedTransform.ByteEntityTransformHolder.INSTANCE;
    }
    private ByteIntrospectedTransform() {
        super(IntrospectedType.BYTE, Byte.class);
    }


    @Override public void serializeEntity( Byte entity, List<Byte> bytes) {
        bytes.add(IntrospectedType.BYTE.getCode());
        bytes.add(entity);
    }

    @Override public Byte  deserializeEntity(Iterator<Byte> bytes) {
        return bytes.next();
    }
}