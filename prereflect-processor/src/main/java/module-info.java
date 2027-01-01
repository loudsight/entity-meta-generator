// Annotation processor that generates Meta and Schema classes at compile time.
module com.loudsight.introspection.processor {
    requires java.compiler;
    requires com.loudsight.introspection;
    requires com.squareup.javapoet;
    requires static com.google.auto.service;
    requires static org.jspecify;
    requires static com.github.spotbugs.annotations;

    provides javax.annotation.processing.Processor
        with com.loudsight.introspection.processor.processors.IntrospectAnnotationProcessor;
}
