package com.loudsight.introspection.serialization.transform;

import com.loudsight.introspection.MetaRepository;
import com.loudsight.introspection.serialization.IntrospectedTransform;
import com.loudsight.introspection.serialization.IntrospectedType;

import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class EnumIntrospectedTransform extends IntrospectedTransform<Object> {

    private static final class EnumEntityTransformHolder {
        private static final EnumIntrospectedTransform INSTANCE = new EnumIntrospectedTransform();
    }
    // global access point
    public static EnumIntrospectedTransform getInstance() {
        return EnumIntrospectedTransform.EnumEntityTransformHolder.INSTANCE;
    }
    private EnumIntrospectedTransform() {
        super(IntrospectedType.ENUM, Enum.class);
    }


    @Override public void serializeEntity( Object entity, List<Byte> bytes) {
        bytes.add(IntrospectedType.ENUM.getCode());

        var meta = MetaRepository.getInstance().getMeta(entity.getClass());

        writeStr(meta.getTypeName(), bytes);
        writeStr(((Enum<?>)entity).name(), bytes);
    }

    @Override public Object  deserializeEntity(Iterator<Byte> bytes) {
        var typeName = readStr(bytes);
        var meta = MetaRepository.getInstance().<Enum<?>>getMeta(typeName);
        var enumName = readStr(bytes);

        if (meta == null) {
            // Graceful degrade: return bare enum-name String
            // This occurs on persistence-server for business types not on classpath
            return enumName;
        }

        return meta.newInstance(Map.of("name", enumName));
    }
}
