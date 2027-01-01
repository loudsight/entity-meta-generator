package com.loudsight.introspection;

import com.loudsight.introspection.fixtures.processor.SimpleClass;
import com.loudsight.introspection.fixtures.processor.SimpleEnum;
import com.loudsight.introspection.fixtures.processor.SimpleRecord;
import com.loudsight.introspection.model.IntrospectedField;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests that verify the annotation processor correctly generates Meta classes
 * and that MetaRepository can load and use them to introspect annotated types.
 */
public class SimpleEntityMetaGenerationTests {

    @Test
    public void verifySimpleClassMetaLoadedFromRepository() {
        // The Meta class should have been generated and MetaRepository should load it
        Meta<SimpleClass> meta = Objects.requireNonNull(MetaRepository.getInstance().getMeta(SimpleClass.class));
        
        assertNotNull(meta, "SimpleClassMeta should be generated and loadable");
        assertEquals(SimpleClass.class, meta.getTypeClass());
        assertEquals("SimpleClass", meta.getSimpleTypeName());
        assertTrue(meta.getTypeName().endsWith("SimpleClass"));
    }

    @Test
    public void verifySimpleClassMetaProvideFields() {
        Meta<SimpleClass> meta = Objects.requireNonNull(MetaRepository.getInstance().getMeta(SimpleClass.class));
        
        assertNotNull(meta);
        
        // Get fields from generated Meta
        Collection<IntrospectedField<SimpleClass, ?>> fields = meta.getFields();
        assertNotNull(fields);
        assertFalse(fields.isEmpty(), "SimpleClass should have fields");
        
        // Verify we can get specific fields
        IntrospectedField<SimpleClass, ?> iField = meta.getFieldByName("i");
        assertNotNull(iField, "SimpleClass should have 'i' field");
        
        IntrospectedField<SimpleClass, ?> sField = meta.getFieldByName("s");
        assertNotNull(sField, "SimpleClass should have 's' field");
    }

    @Test
    public void verifySimpleClassMetaCanConvertToMap() {
        Meta<SimpleClass> meta = Objects.requireNonNull(MetaRepository.getInstance().getMeta(SimpleClass.class));
        
        SimpleClass instance = new SimpleClass();
        instance.setI(42);
        instance.setS("test");
        instance.setD(3.14);
        
        // Use Meta to convert entity to map
        Map<String, Object> map = meta.toMap(instance);
        assertNotNull(map);
        assertEquals(42, map.get("i"));
        assertEquals("test", map.get("s"));
        assertEquals(3.14, map.get("d"));
    }

    @Test
    public void verifySimpleEnumMetaLoadedFromRepository() {
        // SimpleEnum is also annotated with @Introspect
        Meta<SimpleEnum> meta = MetaRepository.getInstance().getMeta(SimpleEnum.class);
        
        assertNotNull(meta, "SimpleEnumMeta should be generated and loadable");
        assertEquals(SimpleEnum.class, meta.getTypeClass());
        assertEquals("SimpleEnum", meta.getSimpleTypeName());
    }

    @Test
    public void verifySimpleRecordMetaLoadedFromRepository() {
        Meta<SimpleRecord> meta = MetaRepository.getInstance().getMeta(SimpleRecord.class);
        
        assertNotNull(meta, "SimpleRecordMeta should be generated and loadable");
        assertEquals(SimpleRecord.class, meta.getTypeClass());
        assertEquals("SimpleRecord", meta.getSimpleTypeName());
    }

    @Test
    public void verifyRecordMetaProvideFields() {
        Meta<SimpleRecord> meta = MetaRepository.getInstance().getMeta(SimpleRecord.class);
        
        assertNotNull(meta);
        
        // Get fields from generated Meta for record
        Collection<IntrospectedField<SimpleRecord, ?>> fields = meta.getFields();
        assertNotNull(fields);
        assertFalse(fields.isEmpty(), "SimpleRecord should have fields");
        
        // Verify we can get specific record fields
        IntrospectedField<SimpleRecord, ?> iField = meta.getFieldByName("i");
        assertNotNull(iField, "SimpleRecord should have 'i' field");
        
        IntrospectedField<SimpleRecord, ?> bField = meta.getFieldByName("b");
        assertNotNull(bField, "SimpleRecord should have 'b' field");
    }

}
