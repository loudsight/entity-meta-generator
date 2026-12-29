package com.loudsight.introspection.serialization.transform;

import com.loudsight.introspection.serialization.IntrospectedType;
import com.loudsight.useful.helper.ClassHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ListIntrospectedTransform extends CollectionIntrospectedTransform<List<?>> {

private static final class ListEntityTransformHolder {
    private static final ListIntrospectedTransform INSTANCE = new ListIntrospectedTransform();
}
    // global access point
    public static ListIntrospectedTransform getInstance() {
        return ListEntityTransformHolder.INSTANCE;
    }


    private ListIntrospectedTransform() {
        super(IntrospectedType.LIST, ClassHelper.<Class<List<?>>>uncheckedCast(List.class));
    }

    @Override public List<?> newCollection(int size, Function<Integer, Object> init) {
        var list = new ArrayList<>(size);
        for (int i  = 0; i  < size; i ++) {
            list.add(init.apply(i));
        }
        return list;
    }
}
