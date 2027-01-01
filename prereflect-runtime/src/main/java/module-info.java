// Runtime types of Loudsight introspection: Meta, its members and serialization.
module com.loudsight.introspection {
    requires transitive com.loudsight.useful.helper;
    requires transitive org.agrona;
    requires static transitive org.jspecify;

    exports com.loudsight.introspection;
    exports com.loudsight.introspection.annotation;
    exports com.loudsight.introspection.collection;
    exports com.loudsight.introspection.model;
    exports com.loudsight.introspection.serialization;
    exports com.loudsight.introspection.serialization.transform;
}
