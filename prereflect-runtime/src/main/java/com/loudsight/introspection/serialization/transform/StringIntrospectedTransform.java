package com.loudsight.introspection.serialization.transform;

import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.List;

import com.loudsight.introspection.serialization.IntrospectedTransform;
import com.loudsight.introspection.serialization.IntrospectedType;

/**
 * IntrospectedTransform implementation for String types.
 */
public final class StringIntrospectedTransform extends IntrospectedTransform<String> {

    /**
     * Holder for singleton instance.
     */
    private static final class StringEntityTransformHolder {
        private static final StringIntrospectedTransform INSTANCE = new StringIntrospectedTransform();
    }
    /**
     * Returns singleton instance of StringIntrospectedTransform.
     * @return the singleton instance
     */
    public static StringIntrospectedTransform getInstance() {
        return StringIntrospectedTransform.StringEntityTransformHolder.INSTANCE;
    }
    private StringIntrospectedTransform() {
        super(IntrospectedType.STRING, String.class);
    }
    @Override
    public void serializeEntity(String entity, List<Byte> bytes) {
        bytes.add(IntrospectedType.STRING.getCode());
        // The length counts the bytes that follow (UTF-8), not characters, so the reader stays aligned.
        var utf8 = entity.getBytes(StandardCharsets.UTF_8);
        writeInt(utf8.length, bytes);
        for (var b : utf8) {
            bytes.add(b);
        }
    }

    @Override
    public String deserializeEntity(Iterator<Byte> bytes) {
        return readStr(bytes);
    }


    @Override
    public boolean canTransform(Object entity) {
        return entity instanceof String;
    }
}