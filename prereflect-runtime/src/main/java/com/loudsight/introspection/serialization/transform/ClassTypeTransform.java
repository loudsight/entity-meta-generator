package com.loudsight.introspection.serialization.transform;

import com.loudsight.introspection.serialization.IntrospectedTransform;
import com.loudsight.introspection.serialization.IntrospectedType;
import com.loudsight.useful.helper.ClassHelper;

import java.util.Iterator;
import java.util.List;

public final class ClassTypeTransform extends IntrospectedTransform<Class<?>> {

private static final class ClassTypeTransformHolder {
    private static final ClassTypeTransform INSTANCE = new ClassTypeTransform();
}
    // global access point
    public static ClassTypeTransform getInstance() {
        return ClassTypeTransformHolder.INSTANCE;
    }
    private ClassTypeTransform() {
        super(IntrospectedType.CLASS, ClassHelper.<Class<Class<?>>>uncheckedCast(Class.class));
    }

    @Override public void serializeEntity( Class<?> entity, List<Byte> bytes) {
        bytes.add(IntrospectedType.CLASS.getCode());
        writeStr(entity.getName(), bytes);
    }

    @Override public Class<?>  deserializeEntity(Iterator<Byte> bytes) {
        var className = readStr(bytes);

        try {
            return Class.forName(className);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }
}