package com.loudsight.introspection.serialization.transform;

import com.loudsight.introspection.serialization.IntrospectedType;
import com.loudsight.useful.helper.ClassHelper;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

public final class SetIntrospectedTransform extends CollectionIntrospectedTransform<Set<?>> {

    private static final class SetEntityTransformHolder {
        private static final SetIntrospectedTransform INSTANCE = new SetIntrospectedTransform();
    }
    // global access point
    public static SetIntrospectedTransform getInstance() {
        return SetEntityTransformHolder.INSTANCE;
    }


    private SetIntrospectedTransform() {
        super(IntrospectedType.SET, ClassHelper.<Class<Set<?>>>uncheckedCast(Set.class));
    }

    @Override public Set<?> newCollection(int size, Function<Integer, Object> init) {
        var set = new HashSet<>(size);
        for (int i  = 0; i  < size; i ++) {
            set.add(init.apply(i));
        }
        return set;
    }
}