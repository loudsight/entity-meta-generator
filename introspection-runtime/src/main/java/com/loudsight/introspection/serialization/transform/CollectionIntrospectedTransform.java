package com.loudsight.introspection.serialization.transform;

import com.loudsight.introspection.serialization.IntrospectedTransform;
import com.loudsight.introspection.serialization.IntrospectedTransforms;
import com.loudsight.introspection.serialization.IntrospectedType;

import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;

public abstract class CollectionIntrospectedTransform<T extends Collection<?>> extends IntrospectedTransform<T> {
    public CollectionIntrospectedTransform(IntrospectedType entityType, Class<T> kClass) {
        super(entityType, kClass);
    }

    abstract T newCollection(int size, Function<Integer, Object> init);

    @Override public void serializeEntity( T entity, List<Byte> bytes) {
        bytes.add(entityType.getCode());
        writeInt(entity.size(), bytes);

        entity.forEach(it -> {
            if (it == null) {
                bytes.add(IntrospectedType.NULL.getCode());
            } else {
                serialize(it, bytes);
            }
        });
    }

    @Override public T  deserializeEntity(Iterator<Byte> bytes) {
        var size = readInt(bytes);

        return newCollection(size, it -> {
            var entityType1 = IntrospectedType.getEntityType(bytes.next());
            var transform = IntrospectedTransforms.getInstance().getEntityTransform(entityType1);
            return transform.deserializeEntity(bytes);
        });
    }
}