package com.loudsight.introspection.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Names the scope a caller needs for a method of an {@link Introspect} interface. It is recorded
 * in the generated metadata ({@code IntrospectedMethod.scope()}); enforcing it is up to whoever calls
 * the method on a caller's behalf.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
public @interface RequiresScope {
    /**
     * The scope name; must not be blank.
     * @return the scope name
     */
    String value();
}
