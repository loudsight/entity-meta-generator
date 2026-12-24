package com.loudsight.introspection.serialization.transform;

import com.loudsight.introspection.Schema;
import com.loudsight.introspection.model.SchemaField;
import com.loudsight.introspection.serialization.IntrospectedTransform;
import com.loudsight.introspection.serialization.IntrospectedType;

import java.util.Iterator;
import java.util.List;

/**
 * Hand-written IntrospectedTransform for Schema.
 * Schema cannot carry a generated Meta (introspection-runtime cannot depend on its own
 * annotation processor), so it is wire-serialized directly here, alongside the other hand-written
 * core-type transforms (e.g. TemporalIntrospectedTransform). This is required for schema registration
 * (PersistenceApiClient sends List&lt;Schema&gt; over Aeron) to work at all.
 */
public final class SchemaIntrospectedTransform extends IntrospectedTransform<Schema> {

    private static final class SchemaEntityTransformHolder {
        private static final SchemaIntrospectedTransform INSTANCE = new SchemaIntrospectedTransform();
    }

    public static SchemaIntrospectedTransform getInstance() {
        return SchemaEntityTransformHolder.INSTANCE;
    }

    private SchemaIntrospectedTransform() {
        super(IntrospectedType.SCHEMA, Schema.class);
    }

    @Override
    public void serializeEntity(Schema entity, List<Byte> bytes) {
        bytes.add(IntrospectedType.SCHEMA.getCode());
        serialize(entity.typeName(), bytes);
        serialize(entity.packageName(), bytes);
        serialize(entity.simpleTypeName(), bytes);
        serialize(entity.isEnum(), bytes);
        serialize(entity.isRecord(), bytes);
        serialize(entity.fields(), bytes);
        serialize(entity.typeHierarchy(), bytes);
    }

    @Override
    public Schema deserializeEntity(Iterator<Byte> bytes) {
        String typeName = deserialize(bytes);
        String packageName = deserialize(bytes);
        String simpleTypeName = deserialize(bytes);
        Boolean isEnum = deserialize(bytes);
        Boolean isRecord = deserialize(bytes);
        List<SchemaField> fields = deserialize(bytes);
        List<String> typeHierarchy = deserialize(bytes);
        return new Schema(typeName, packageName, simpleTypeName, isEnum, isRecord, fields, typeHierarchy);
    }
}
