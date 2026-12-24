# Loudsight Entity Meta Generator

## Introduction

The Loudsight Entity Meta Generator is an annotation processor that introspects Plain Old Java Objects (POJOs) annotated with `@com.loudsight.introspection.annotation.Introspect` and extracts metadata about the POJOs that'sthen used to generate classes implementing the `com.loudsight.introspection.Meta<T>` interface.

## Purpose

The purpose of this annotation processor is to automate the extraction of metadata (i.e. fields, constructors, annotations, and more) from Java POJOs and generate classes that expose the metadata by implementing the `Meta<T>` interface. This generated code enables easy access during development to metadata that would otherwise have to be accessed at runtime via the Reflection API.

## Requirements

JDK 25 or newer.

Since JDK 23 `javac` no longer runs annotation processors it merely finds on the class path. Without
`proc=full` (or an explicit processor path) the build succeeds, no `*Meta` class is generated, and
the first use of one fails to compile.

## Setup

The coordinates below are not on Maven Central yet: build and install this repository to use them.
Releases up to 0.2.0 are published as `com.loudsight.meta:entity-meta-generator-lib` and
`com.loudsight.meta:entity-meta-processor`, with types under `com.loudsight.meta` and an `Entity` prefix
where these have `Introspected`; see [Changes since 0.2.0](#changes-since-020).

With Maven:

```xml
<dependencies>
    <dependency>
        <groupId>com.loudsight.introspection</groupId>
        <artifactId>introspection-runtime</artifactId>
        <version>0.2.1-SNAPSHOT</version>
    </dependency>
    <dependency>
        <groupId>com.loudsight.introspection</groupId>
        <artifactId>introspection-processor</artifactId>
        <version>0.2.1-SNAPSHOT</version>
        <scope>provided</scope>
    </dependency>
</dependencies>

<build>
    <plugins>
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-compiler-plugin</artifactId>
            <version>3.14.0</version>
            <configuration>
                <release>25</release>
                <proc>full</proc>
            </configuration>
        </plugin>
    </plugins>
</build>
```

With Gradle:

```kotlin
dependencies {
    implementation("com.loudsight.introspection:introspection-runtime:0.2.1-SNAPSHOT")
    annotationProcessor("com.loudsight.introspection:introspection-processor:0.2.1-SNAPSHOT")
}
```

With plain `javac`, add `-proc:full` to a class path that holds both artifacts and their dependencies.

## Quick start

Annotate a type. `src/main/java/com/example/Person.java`:

<!-- quickstart: com/example/Person.java -->
```java
package com.example;

import com.loudsight.introspection.annotation.Introspect;

@Introspect
public class Person {
    private String name;
    private int age;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }
}
```

The compiler generates `PersonMeta` and `PersonSchema` beside it. `src/main/java/com/example/Main.java`:

<!-- quickstart: com/example/Main.java -->
```java
package com.example;

import java.util.Map;
import java.util.TreeMap;

public class Main {
    public static void main(String[] args) {
        PersonMeta meta = PersonMeta.getInstance();

        meta.getFields().forEach(field ->
                System.out.println(field.name() + ": " + field.typeClass().getSimpleName()));

        Person john = meta.newInstance(Map.of("name", "John", "age", 30));
        System.out.println(john.getName() + " is " + john.getAge());
        System.out.println(new TreeMap<>(meta.toMap(john)));
    }
}
```

It prints:

<!-- quickstart: output -->
```text
age: Integer
name: String
John is 30
{age=30, name=John}
```

`MetaRepository.getInstance().getMeta(Person.class)` finds the same `Meta` when the type is only known
at runtime.

## What is generated

`clazz` defaults to the annotated type; `@Introspect(clazz = X.class)` still works.

`<X>Meta` implements `Meta<X>`: `getFields()`, `getFieldByName()`, `getConstructors()`,
`newInstance(Map)`, `toMap()`, `getMethods()` and `getAnnotations()`.

- A nested type `Outer.Nested` gets the top-level classes `Outer$NestedMeta` and
  `Outer$NestedSchema`. It must be static and not private.
- A field is read through `getX()` (for a boolean also `x()` or `isX()`), otherwise directly if it is
  not private. A private field with no such method is listed but reads as `null`.
- `newInstance(Map)` throws a `ClassCastException` naming the parameter, field or key that was wrong.
- `getMethods()` of a class lists its public instance methods, without those of `java.*` types and
  overrides of `Object`'s. Generic methods, checked exceptions, wildcards, type variables and generic
  arrays are left out.
- In `getAnnotations()` and `IntrospectedMethod.annotations()` only explicitly written values appear; a
  class or enum constant value is its name, as a `String`.

Known limitations: compilation fails for a class with two methods of the same name, or with a field or
method parameter whose type is a type variable.

## Changes since 0.2.0

Not in the released artifacts yet: the new coordinates, packages and type names, the module
descriptors, the `clazz` default, array fields and parameters, fields without `getX()`, nested types,
the `newInstance(Map)` messages, and `getMethods()`/`getAnnotations()` for classes (both are empty in
0.2.0).

## Interfaces

An interface annotated `@Introspect` gets a `<X>Meta` class whose
`getMethods()` lists its own and inherited instance methods (static and private ones are left out).
Each `IntrospectedMethod` carries:

- the method name, and `parameters()` with their names, classes and `genericType()`;
- `returnType()` and `genericReturnType()` (an `IntrospectedTypeRef`, for example `List<String>`);
- `scope()`, the value of `@com.loudsight.introspection.annotation.RequiresScope` on the method, if any;
- `invoke(instance, args...)`, a generated direct call (no reflection).

```java
@Introspect
public interface GreetingService {
    @RequiresScope("greetings:read")
    List<String> greet(String name, int times);
}
```

No `<X>Schema` is generated, and the interface is not listed in the resource files below. The
compilation fails if the interface is nested or generic, or a method is generic, throws a checked
exception, or uses a wildcard, a type variable or a generic array. Parameter names of methods
inherited from an already compiled interface are only kept if it was compiled with `-parameters`.

## Generated resource files

Besides the generated classes, the processor writes two resources into the compiled classes:

- `META-INF/introspect-types.index`: the fully-qualified name of every `@Introspect` type, one per line.
- `META-INF/introspect-schemas.tsv`: one line per `@Introspect` type, sorted by type name, UTF-8,
  every line terminated by `\n`, with three tab-separated columns:
  1. the fully-qualified type name;
  2. the type's `Schema.fingerprint()` (64 hex characters), the same value the generated `<X>Schema`
     yields at runtime;
  3. the type's field names: the `name()` of every `Schema.fields()` entry, sorted (Java `String` order)
     and joined with `,`, with no spaces; empty (the line ends with a tab) for a type with no fields.
     Field names are Java identifiers, so they never contain a comma or a tab.

For example, a `Person` with fields `name` and `age` gives
`com.example.Person<TAB><fingerprint><TAB>age,name`.

The file lets a build compare its schemas with ones stored elsewhere (by fingerprint, and by field
names against stored property keys) before it is deployed. Readers split each line on tab and the
third column on comma.


## Troubleshooting

If you have issues or questions, you can seek assistance in the following ways:

1. **Raise an Issue**: If you believe you've found a bug, have a feature request, or need help with something specific to the annotation processor, please visit the project's [GitHub Issues Page](https://github.com/loudsight/entity-meta-generator/issues). Here, you can search for existing issues or open a new one to report your problem or request assistance. Please provide as much detail as possible to help us understand the issue.

2. **Contribute a Patch**: Contributions to the project are welcome and greatly appreciated. If you have a solution to an existing issue or want to propose an enhancement, consider contributing code to the project. Please follow the project's [contribution guidelines](https://github.com/loudsight/entity-meta-generator/blob/master/CONTRIBUTING.md) for more information on how to get started.


Feedback and contributions are welcome!

---

