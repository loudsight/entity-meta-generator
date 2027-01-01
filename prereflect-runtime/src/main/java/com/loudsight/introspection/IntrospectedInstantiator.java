package com.loudsight.introspection;

import java.lang.invoke.MethodType;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.loudsight.introspection.model.IntrospectedConstructor;
import com.loudsight.introspection.model.IntrospectedField;
import com.loudsight.introspection.model.IntrospectedParameter;
import com.loudsight.introspection.serialization.TypeConverters;

public final class IntrospectedInstantiator {

    private static final class EntityInstantiatorHolder {
        private static final IntrospectedInstantiator INSTANCE = new IntrospectedInstantiator();
    }
    // global access point
    public static IntrospectedInstantiator getInstance() {
        return IntrospectedInstantiator.EntityInstantiatorHolder.INSTANCE;
    }
    private IntrospectedInstantiator() {
    }

    private <T> Object[] getParameters(IntrospectedConstructor constructor,
                                  Map<String, IntrospectedField<T, ?>> fieldsMap,
                                  Map<String, ?> entityMap) {
        return constructor.getParameters()
                .stream()
            .map(it -> {
                var fieldName = it.name();
//            var type = it.parameterType.qualifiedName!!
                var fieldValue = entityMap.get(fieldName);

                if (fieldValue == null) {
                    return null;
                }
                var field = fieldsMap.get(fieldName);
                if (field == null) {
                    return fieldValue;
                }

                Object convertedValue;
                if (field.isEnum() && fieldValue instanceof String enumName) {
                    convertedValue = convertEnumValue(field.typeClass(), enumName);
                } else {
                    convertedValue = TypeConverters.getInstance().convert(fieldValue, field.typeClass());
                }

                return convertedValue;
            })
            .toArray();
    }

    @SuppressWarnings("unchecked")
    public <T> T invoke(Collection<IntrospectedConstructor> constructors,
                        Map<String, IntrospectedField<T, ?>> fieldsMap,
                        Map<String, ?> paramsMap) {
        requireStringKeys(paramsMap);
        int size;
        if (paramsMap.containsKey("__className__")) {
            size = paramsMap.size() - 1;
        } else {
            size = paramsMap.size();
        }

        // If paramsMap is empty, try no-arg constructor directly
        if (size == 0) {
            var c = constructors
                    .stream()
                    .filter(it -> it.getParameters().isEmpty())
                    .toList();

            if (!c.isEmpty()) {
                return c.get(0).<T>newInstance();
            }
            throw new IllegalStateException("Cannot invoke any constructors with " + paramsMap);
        }

        // Try exact match first
        var c = findConstructors(constructors, fieldsMap, size, true);
        if (!c.isEmpty()) {
            return instantiateWithConstructor(c.get(0), fieldsMap, paramsMap);
        }

        // Fallback: try constructors matching subset of parameters
        c = findConstructors(constructors, fieldsMap, size, false);
        if (!c.isEmpty()) {
            return instantiateWithConstructor(c.get(0), fieldsMap, paramsMap);
        }

        // Try no-arg constructor
        c = constructors
                .stream()
                .filter(it -> it.getParameters().isEmpty())
                .toList();

        if (c.isEmpty()) {
            throw new IllegalStateException("Cannot invoke any constructors with " + paramsMap);
        }

        var entity = c.get(0).<T>newInstance();

        paramsMap
                .entrySet()
                .stream()
                .filter(e -> fieldsMap.containsKey(e.getKey()))
                .forEach(e -> {
                    var fieldName = e.getKey();
                    var fieldValue = e.getValue();
                    var field = Objects.requireNonNull(fieldsMap.get(fieldName));
                    Object convertedValue;
                    if (field.isEnum() && fieldValue instanceof String enumName) {
                        convertedValue = convertEnumValue(field.typeClass(), enumName);
                    } else {
                        convertedValue = TypeConverters.getInstance().convert(fieldValue, field.typeClass());
                    }
                    setField(entity, field, convertedValue);
                });
        return entity;
    }

    private <T> void setExtraFields(T entity, IntrospectedConstructor constructor,
                                     Map<String, IntrospectedField<T, ?>> fieldsMap,
                                     Map<String, ?> paramsMap) {
        paramsMap.entrySet().stream()
                .filter(e -> fieldsMap.containsKey(e.getKey()) && fieldsMap.get(e.getKey()).setter() != null)
                .filter(e -> !constructor.getParameters().stream().map(IntrospectedParameter::name).toList().contains(e.getKey()))
                .forEach(e -> {
                    var field = Objects.requireNonNull(fieldsMap.get(e.getKey()));
                    Object convertedValue;
                    if (field.isEnum() && e.getValue() instanceof String enumName) {
                        convertedValue = convertEnumValue(field.typeClass(), enumName);
                    } else {
                        convertedValue = TypeConverters.getInstance().convert(e.getValue(), field.typeClass());
                    }
                    setField(entity, field, convertedValue);
                });
    }

    private static void requireStringKeys(Map<?, ?> paramsMap) {
        for (Object key : paramsMap.keySet()) {
            if (!(key instanceof String)) {
                throw new ClassCastException("newInstance: the map key " + key + " is a "
                        + (key == null ? "null" : key.getClass().getName()) + ", field names are Strings");
            }
        }
    }

    private static <T> void setField(T entity, IntrospectedField<T, ?> field, Object value) {
        try {
            field.set(entity, value);
        } catch (ClassCastException e) {
            throw explain("field \"" + field.name() + "\"", field.typeClass(), value, e);
        }
    }

    private static Object construct(IntrospectedConstructor constructor, Object... values) {
        try {
            return constructor.newInstance(values);
        } catch (ClassCastException e) {
            var declared = constructor.getParameters();
            for (int i = 0; i < values.length; i++) {
                var type = declared.get(i).parameterType();
                if (values[i] != null && !boxed(type).isInstance(values[i])) {
                    throw explain("constructor parameter \"" + declared.get(i).name() + "\"", type, values[i], e);
                }
            }
            throw e;
        }
    }

    /** The same exception, saying what was wrong; unchanged if the value was not the cause. */
    private static ClassCastException explain(String target, Class<?> type, Object value, ClassCastException cause) {
        if (value == null || boxed(type).isInstance(value)) {
            return cause;
        }
        var clear = new ClassCastException("newInstance: " + target + " needs a " + type.getTypeName()
                + " but the map holds a " + value.getClass().getTypeName());
        clear.initCause(cause);
        return clear;
    }

    private static Class<?> boxed(Class<?> type) {
        return MethodType.methodType(type).wrap().returnType();
    }

    /**
     * Converts a wire-degraded enum name String back to a real enum instance. Throws a clear,
     * immediate exception if the enum type isn't resolvable on this JVM, rather than letting a
     * NullPointerException surface later and further from the actual cause (or worse, silently
     * dropping the field - setExtraFields only sets fields it successfully converts).
     */
    private Object convertEnumValue(Class<?> enumType, String enumName) {
        var meta = MetaRepository.getInstance().getMeta(enumType);
        if (meta == null) {
            throw new IllegalStateException("Cannot resolve Meta for enum type " + enumType.getName()
                    + " to convert value \"" + enumName + "\" - the enum type is not on this JVM's classpath");
        }
        return meta.newInstance(Map.of("name", enumName));
    }

    /**
     * Candidate constructors are filtered against the entity's known fields ({@code fieldsMap}),
     * not against the data actually supplied for this instance ({@code paramsMap}). A
     * constructor parameter with no corresponding value in {@code paramsMap} - e.g. a field that
     * was legitimately {@code null} and so was never serialized/persisted as a key at all -
     * still resolves correctly via {@link #getParameters}, which treats a missing entry the same
     * as an explicit {@code null}. Requiring {@code paramsMap} to literally contain every
     * parameter name (the previous behavior) meant a single null field on a record - which has
     * only its canonical constructor and no no-arg fallback - made every candidate constructor
     * fail this check, causing "Cannot invoke any constructors" for otherwise well-formed data.
     */
    private List<IntrospectedConstructor> findConstructors(Collection<IntrospectedConstructor> constructors,
                                                      Map<String, ?> fieldsMap, int size, boolean exactMatch) {
        return constructors
                .stream()
                .filter(it -> !it.getParameters().isEmpty() && fieldsMap.keySet().containsAll(it.getParameters().stream().map(IntrospectedParameter::name).toList()))
                .filter(it -> exactMatch ? it.getParameters().size() >= size : it.getParameters().size() < size)
                .sorted((a, b) -> Integer.compare(b.getParameters().size(), a.getParameters().size()))
                .toList();
    }

    @SuppressWarnings("unchecked")
    private <T> T instantiateWithConstructor(IntrospectedConstructor constructor,
                                              Map<String, IntrospectedField<T, ?>> fieldsMap,
                                              Map<String, ?> paramsMap) {
        var parameters = getParameters(constructor, fieldsMap, paramsMap);
        T entity = (T) construct(constructor, parameters);
        setExtraFields(entity, constructor, fieldsMap, paramsMap);
        return entity;
    }
}
