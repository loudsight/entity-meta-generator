package com.loudsight.introspection.serialization.transform;

import java.util.Iterator;
import java.util.List;

import com.loudsight.introspection.serialization.IntrospectedTransform;
import com.loudsight.introspection.serialization.IntrospectedType;

/**
 * IntrospectedTransform implementation for Boolean types.
 */
public final class BooleanIntrospectedTransform extends IntrospectedTransform<Boolean> {

/**
 * Holder for singleton instance.
 */
private static final class BooleanEntityTransformHolder {
    private static final BooleanIntrospectedTransform INSTANCE = new BooleanIntrospectedTransform();
}
    /**
     * Returns singleton instance of BooleanIntrospectedTransform.
     * @return the singleton instance
     */
    public static BooleanIntrospectedTransform getInstance() {
        return BooleanEntityTransformHolder.INSTANCE;
    }
    private BooleanIntrospectedTransform() {
        super(IntrospectedType.BOOLEAN, boolean.class, Boolean.class);
    }

    @Override
    public void serializeEntity(Boolean entity, List<Byte> bytes) {
        bytes.add(IntrospectedType.BOOLEAN.getCode());
        if (entity) {
            bytes.add(Integer.valueOf(1).byteValue());
        } else {
            bytes.add(Integer.valueOf(0).byteValue());
        }
    }

    @Override
    public Boolean deserializeEntity(Iterator<Byte> bytes) {
        return 1 - bytes.next() == 0;
    }
}