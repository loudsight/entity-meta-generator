package com.loudsight.introspection.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE})
public @interface Introspect {
    /**
     * The type to introspect.
     * @return the type, or {@code void.class} (the default) for the annotated type itself
     */
    Class<?> clazz() default void.class;
}
