package com.loudsight.introspection.serialization.transform;

import com.loudsight.introspection.model.SchemaField;
import com.loudsight.introspection.serialization.IntrospectedTransform;
import com.loudsight.introspection.serialization.IntrospectedType;

import java.util.Iterator;
import java.util.List;

/**
 * Hand-written IntrospectedTransform for SchemaField.
 * SchemaField cannot carry a generated Meta (introspection-runtime cannot depend on its own
 * annotation processor), so it is wire-serialized directly here, alongside the other hand-written
 * core-type transforms (e.g. TemporalIntrospectedTransform).
 */
public final class SchemaFieldIntrospectedTransform extends IntrospectedTransform<SchemaField> {

    private static final class SchemaFieldEntityTransformHolder {
        private static final SchemaFieldIntrospectedTransform INSTANCE = new SchemaFieldIntrospectedTransform();
    }

    public static SchemaFieldIntrospectedTransform getInstance() {
        return SchemaFieldEntityTransformHolder.INSTANCE;
    }

    private SchemaFieldIntrospectedTransform() {
        super(IntrospectedType.SCHEMA_FIELD, SchemaField.class);
    }

    @Override
    public void serializeEntity(SchemaField entity, List<Byte> bytes) {
        bytes.add(IntrospectedType.SCHEMA_FIELD.getCode());
        serialize(entity.name(), bytes);
        serialize(entity.typeName(), bytes);
        serialize(entity.isEnum(), bytes);
        serialize(entity.isCollection(), bytes);
        serialize(entity.isId(), bytes);
        serialize(entity.isTransient(), bytes);
    }

    @Override
    public SchemaField deserializeEntity(Iterator<Byte> bytes) {
        String name = deserialize(bytes);
        String typeName = deserialize(bytes);
        Boolean isEnum = deserialize(bytes);
        Boolean isCollection = deserialize(bytes);
        Boolean isId = deserialize(bytes);
        Boolean isTransient = deserialize(bytes);
        return new SchemaField(name, typeName, isEnum, isCollection, isId, isTransient);
    }
}
