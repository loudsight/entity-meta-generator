package com.loudsight.meta.entity;

import java.util.List;
import java.util.Optional;

import com.loudsight.meta.annotation.RequiresScope;


/**
 * Record representing a method of an entity.
 * @param <T> the entity type
 * @param <R> the return type
 * @param name the method name
 * @param parameters the method parameters
 * @param returnType the return type class
 * @param annotations the annotations on this method
 * @param invoker the function to invoke the method
 * @param genericReturnType the return type with its type arguments
 */
public record EntityMethod<T, R>(String name,
                                 List<EntityParameter> parameters,
                                 Class<R>     returnType,
                                 List<EntityAnnotation> annotations,
                                 Invoker<T, R> invoker,
                                 EntityTypeRef genericReturnType) {

    // Canonical constructor - defensively copies the list components.
    public EntityMethod {
        parameters = List.copyOf(parameters);
        annotations = List.copyOf(annotations);
    }

    /**
     * Constructs an EntityMethod whose return type has no type arguments.
     * @param name the method name
     * @param parameters the method parameters
     * @param returnType the return type class
     * @param annotations the annotations on this method
     * @param invoker the function to invoke the method
     */
    public EntityMethod(String name,
                        List<EntityParameter> parameters,
                        Class<R> returnType,
                        List<EntityAnnotation> annotations,
                        Invoker<T, R> invoker) {
        this(name, parameters, returnType, annotations, invoker, EntityTypeRef.of(returnType));
    }

    /**
     * Calls one particular method directly, without reflection.
     * @param <T> the declaring type
     * @param <R> the return type
     */
    @FunctionalInterface
    public interface Invoker<T, R> {
        /**
         * Invokes the method on the given instance.
         * @param instance the instance
         * @param params the parameters
         * @return the result
         */
        R apply(T instance, Object... params);
    }

    /**
     * The scope named by the method's {@link RequiresScope} annotation.
     * @return the scope, or empty if the method is not annotated
     */
    public Optional<String> scope() {
        return annotations.stream()
                .filter(it -> RequiresScope.class.getName().equals(it.getName()))
                .map(it -> (String) it.getProperties().get("value").getValue())
                .findFirst();
    }

    /**
     * Invokes this method on the given instance.
     * @param instance the instance
     * @param params the parameters, one for each entry of {@link #parameters()}
     * @return the result; {@code null} for a void method
     * @throws IllegalArgumentException if the number of parameters is wrong
     * @throws ClassCastException if a parameter has the wrong class
     */
    public R invoke(T instance, Object... params) {
        if (params.length != parameters.size()) {
            throw new IllegalArgumentException(
                    name + " takes " + parameters.size() + " parameters, got " + params.length);
        }
        return invoker.apply(instance, params);
    }
}
