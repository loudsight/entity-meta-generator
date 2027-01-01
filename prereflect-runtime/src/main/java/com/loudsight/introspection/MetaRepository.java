package com.loudsight.introspection;

import com.loudsight.useful.helper.ClassHelper;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class MetaRepository {
    private static final class MetaRepositoryHolder {
        private static final MetaRepository INSTANCE = new MetaRepository();
    }
    private MetaRepository() {
        // singleton: use getInstance()
    }

    public static MetaRepository getInstance() {
        return MetaRepositoryHolder.INSTANCE;
    }

    private final Map<String, Meta<?>> metaByTypeName = new ConcurrentHashMap<>();
    private final Map<Class<?>, Meta<?>> metaByClass = new ConcurrentHashMap<>();

    private static <T> Meta<T> loadMeta(Class<T> someClass) {
        return loadMeta(someClass.getName());
    }

    // baseClassLoader deliberately comes from baseClass itself, not the context classloader:
    // the generated <Type>Meta class must be loaded by the same classloader as <Type> so the
    // two agree on class identity.
    @SuppressWarnings("PMD.UseProperClassLoader")
    private static <T> Meta<T> loadMeta(String someClassName) {
        try {
            String metaClassName = someClassName + "Meta";
            
            // Load base class first to get its classloader
            Class<?> baseClass = Class.forName(someClassName);
            ClassLoader baseClassLoader = baseClass.getClassLoader();
            
            // Use base class classloader to load meta class
            Class<?> metaClass = Class.forName(metaClassName, true, baseClassLoader);
            
            // Use base class classloader for reflection by setting it as context
            ClassLoader originalContextClassLoader = Thread.currentThread().getContextClassLoader();
            try {
                Thread.currentThread().setContextClassLoader(baseClassLoader);
                var method = metaClass.getMethod("getInstance");
                var result = method.invoke(null);
                return ClassHelper.uncheckedCast(result);
            } finally {
                Thread.currentThread().setContextClassLoader(originalContextClassLoader);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException(e);
        }
    }

    public <T> @Nullable Meta<T> getMeta(Class<T> aClass) {
        try {
            return ClassHelper.uncheckedCast(metaByClass.computeIfAbsent(aClass, it -> {
                var meta = loadMeta(aClass);
                metaByTypeName.put(aClass.getName(), meta);
                return meta;
            }));
        } catch (Exception e) {
            return null;
        }
    }

    public <T> @Nullable Meta<T> getMeta(String typeName) {
        try {
            return ClassHelper.uncheckedCast(metaByTypeName.computeIfAbsent(typeName, it -> {
                var meta = loadMeta(typeName);
                metaByClass.put(meta.getTypeClass(), meta);
                return meta;
            }));
        } catch (Exception e) {
            return null;
        }
    }

    public Set<String> getAllMeta() {
        return SchemaRepository.getInstance().readAllIntrospectTypeNames(Thread.currentThread().getContextClassLoader());
    }

    public Map<String, ?> toMap(Object entity) {
//        val meta = getMeta(entity::class)

//        if (meta == null) {
//            throw IllegalArgumentException("No meta found for entity: $entity")
//        }
        var entityMap = new HashMap<String, Object>();
//        entityMap.put("__typeName__", meta.typeName)
//
        if (entity instanceof Collection<?> entities) {
            entityMap.put("values", entities.stream().filter(Objects::nonNull).map(this::toMap).toList());
        }
//            meta.fields.forEach {
//                val value = it.getValue(entity)
//                if (value != null) {
//                    entityMap.put(it.name, value)
//                }
        return entityMap;
    }
}