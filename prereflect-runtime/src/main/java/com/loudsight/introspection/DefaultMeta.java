package com.loudsight.introspection;

import com.loudsight.introspection.model.IntrospectedAnnotation;
import com.loudsight.introspection.model.IntrospectedConstructor;
import com.loudsight.introspection.model.IntrospectedField;
import com.loudsight.introspection.model.IntrospectedMethod;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.stream.Collectors;

public abstract class DefaultMeta<T> implements Meta<T> {

    private final Schema schema;
    private final Class<T> typeClass;
    private final List<IntrospectedConstructor> constructors;
    private final List<IntrospectedAnnotation> annotations;
    private final List<IntrospectedMethod<T, ?>> methods;

    private final Map<String, IntrospectedField<T, ?>> fieldMap;


    public DefaultMeta(
            Schema schema,
            Class<T> typeClass,
            List<IntrospectedField<T, ?>> fields,
            List<IntrospectedConstructor> constructors,
            List<IntrospectedAnnotation> annotations,
            List<IntrospectedMethod<T, ?>> methods
    ) {
        this.schema = schema;
        this.typeClass = typeClass;
        this.constructors = List.copyOf(constructors);
        this.annotations = List.copyOf(annotations);
        this.methods = List.copyOf(methods);

        var fieldMap = new TreeMap<String, IntrospectedField<T, ?>>(String::compareTo);
        fields.forEach(it -> fieldMap.put(it.name(), it));

        this.fieldMap = Collections.unmodifiableMap(fieldMap);
    }

    @Override
    public Schema getSchema() {
        return schema;
    }

    //    private val methodMap: Map<String, IntrospectedMethod<T, *>>
//        get() {
//            val sortedEntityMethods: List<IntrospectedMethod<T, *>> = ArrayList(entityMethods)
//                .sortedBy { obj: IntrospectedMethod<T, *> -> obj.name }
//
//            return methods.associateBy({ obj: IntrospectedMethod<T, *> -> obj.name }, { it })
//        }

    @Override
    public Class<T> getTypeClass() {
        return typeClass;
    }

    @Override
    public Collection<IntrospectedField<T, ?>> getFields() {
        return fieldMap.values();
    }

    @Override
    public List<IntrospectedConstructor> getConstructors() {
        return constructors;
    }

    @Override
    public List<IntrospectedAnnotation> getAnnotations() {
        return annotations;
    }

    @Override
    public T newInstance() {
        return newInstance(Collections.emptyMap());
    }

    @Override
    public final Map<String, IntrospectedField<T, ?>> getFieldAsMap() {
        return fieldMap;
    }

    @Override
    public final @Nullable IntrospectedField<T, ?> getFieldByName(String name) {
        return fieldMap.get(name);
    }
    // TODO: Implement getMethod when needed

    @Override
    public Map<String, Object> toMap(T entity) {
        return fieldMap
                .entrySet()
                .stream()
                .filter(it -> Objects.nonNull(it.getValue().get(entity)))
            .collect(
                    Collectors.toMap(
                            Map.Entry::getKey,
                            it -> it.getValue().get(entity)
                    )
            );
    }

    @Override
    public List<IntrospectedMethod<T, ?>> getMethods() {
        return methods;
    }

//    fun <T : Object> getRelationships(meta: Meta<T>, entity: T): Map<String?, Object?> {
//        TODO("Not yet implemented")
//    }


}
