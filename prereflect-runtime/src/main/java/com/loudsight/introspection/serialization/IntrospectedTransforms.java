package com.loudsight.introspection.serialization;

import com.loudsight.introspection.serialization.transform.BooleanIntrospectedTransform;
import com.loudsight.introspection.serialization.transform.ByteIntrospectedTransform;
import com.loudsight.introspection.serialization.transform.ClassTypeTransform;
import com.loudsight.introspection.serialization.transform.CustomIntrospectedTransform;
import com.loudsight.introspection.serialization.transform.DoubleIntrospectedTransform;
import com.loudsight.introspection.serialization.transform.EnumIntrospectedTransform;
import com.loudsight.introspection.serialization.transform.IntegerIntrospectedTransform;
import com.loudsight.introspection.serialization.transform.ListIntrospectedTransform;
import com.loudsight.introspection.serialization.transform.LongIntrospectedTransform;
import com.loudsight.introspection.serialization.transform.MapIntrospectedTransform;
import com.loudsight.introspection.serialization.transform.SchemaFieldIntrospectedTransform;
import com.loudsight.introspection.serialization.transform.SchemaIntrospectedTransform;
import com.loudsight.introspection.serialization.transform.SetIntrospectedTransform;
import com.loudsight.introspection.serialization.transform.StringIntrospectedTransform;
import com.loudsight.introspection.serialization.transform.TemporalIntrospectedTransform;
import com.loudsight.introspection.MetaRepository;
import com.loudsight.useful.helper.ClassHelper;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

public final class IntrospectedTransforms {
        private static final class EntityTransformsHolder {
            private static final IntrospectedTransforms INSTANCE = new IntrospectedTransforms();
        }
        public static IntrospectedTransforms getInstance() {
            return EntityTransformsHolder.INSTANCE;
        }
        private final Map<Class<?>, IntrospectedTransform<?>> classToEntityType = new LinkedHashMap<>();
    private final Map<IntrospectedType, IntrospectedTransform<?>> entityTypeToEntityTransform = new LinkedHashMap<>();

    private IntrospectedTransforms() {
        register(ClassTypeTransform.getInstance());
        register(BooleanIntrospectedTransform.getInstance());
        register(ByteIntrospectedTransform.getInstance());
        register(StringIntrospectedTransform.getInstance());
        register(EnumIntrospectedTransform.getInstance());
        register(LongIntrospectedTransform.getInstance());
        register(DoubleIntrospectedTransform.getInstance());
        register(IntegerIntrospectedTransform.getInstance());
        register(ListIntrospectedTransform.getInstance());
        register(SetIntrospectedTransform.getInstance());
        register(MapIntrospectedTransform.getInstance());
        register(TemporalIntrospectedTransform.getInstance());
        register(SchemaFieldIntrospectedTransform.getInstance());
        register(SchemaIntrospectedTransform.getInstance());
        register(CustomIntrospectedTransform.getInstance());
    }

    public void register(IntrospectedTransform<?> entityTransform) {
        entityTransform.getTargetClass().forEach(targetClass -> classToEntityType.put(targetClass, entityTransform));
        entityTypeToEntityTransform.put(entityTransform.entityType, entityTransform);
    }
    public <T> IntrospectedTransform<T> getTransform(IntrospectedType entityType) {
        return ClassHelper.uncheckedCast(entityTypeToEntityTransform.get(entityType));
    }

    public <T> @Nullable IntrospectedTransform<T> getTransform(@Nullable Object entity) {
        if (entity == null) {
            return null;
        }

        for (var entry : classToEntityType.entrySet()) {
            var value = entry.getValue();
//            var key = entry.getKey();
            if (value instanceof CustomIntrospectedTransform) {
                continue;
            }
            if (value.canTransform(entity)) {
                return ClassHelper.uncheckedCast(value);
            }
        }

        if (MetaRepository.getInstance().getMeta(entity.getClass()) != null) {
            return ClassHelper.uncheckedCast(classToEntityType.get(Object.class));
        }

        return null;
    }

    public IntrospectedType getIntrospectedType(Class<?> aClass, Object entity) {
        if (aClass.isArray()) {
            return IntrospectedType.ARRAY;
        }
        if (isSubclassOf(aClass, Map.class) && ((Map<?, ?>)entity).containsKey("__className__")) {
            return IntrospectedType.CUSTOM;
        }
        var x = getTransform(entity);
        if (x == null || x.entityType == IntrospectedType.CUSTOM) {
            if (entity instanceof Enum<?>) {
                return IntrospectedType.ENUM;
            }
            if (entity != null) {
                x = getTransform(entity);
            }
            if (x == null) {
                return IntrospectedType.CUSTOM;
            }
        }
        return x.entityType;
    }

    private static boolean isSubclassOf(Class<?> aClass, Class<?> bClass) {
        return aClass == bClass;
    }
}
