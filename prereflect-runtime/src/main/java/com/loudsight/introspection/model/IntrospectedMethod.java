package com.loudsight.introspection.model;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.loudsight.introspection.annotation.RequiresScope;
import org.jspecify.annotations.Nullable;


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
public record IntrospectedMethod<T, R>(String name,
                                 List<IntrospectedParameter> parameters,
                                 Class<R>     returnType,
                                 List<IntrospectedAnnotation> annotations,
                                 Invoker<T, R> invoker,
                                 IntrospectedTypeRef genericReturnType) {

    // Canonical constructor - defensively copies the list components.
    public IntrospectedMethod {
        parameters = List.copyOf(parameters);
        annotations = List.copyOf(annotations);
    }

    /**
     * Constructs an IntrospectedMethod whose return type has no type arguments.
     * @param name the method name
     * @param parameters the method parameters
     * @param returnType the return type class
     * @param annotations the annotations on this method
     * @param invoker the function to invoke the method
     */
    public IntrospectedMethod(String name,
                        List<IntrospectedParameter> parameters,
                        Class<R> returnType,
                        List<IntrospectedAnnotation> annotations,
                        Invoker<T, R> invoker) {
        this(name, parameters, returnType, annotations, invoker, IntrospectedTypeRef.of(returnType));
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
        @Nullable R apply(T instance, @Nullable Object... params);
    }

    /**
     * The scope named by the method's {@link RequiresScope} annotation.
     * @return the scope, or empty if the method is not annotated
     */
    public Optional<String> scope() {
        return annotations.stream()
                .filter(it -> RequiresScope.class.getName().equals(it.getName()))
                .map(it -> (String) Objects.requireNonNull(it.getProperties().get("value")).getValue())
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
    public @Nullable R invoke(T instance, @Nullable Object... params) {
        if (params.length != parameters.size()) {
            throw new IllegalArgumentException(
                    name + " takes " + parameters.size() + " parameters, got " + params.length);
        }
        return invoker.apply(instance, params);
    }
}
