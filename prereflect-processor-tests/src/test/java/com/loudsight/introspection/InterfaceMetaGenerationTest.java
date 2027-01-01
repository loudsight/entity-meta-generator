package com.loudsight.introspection;

import com.loudsight.introspection.model.IntrospectedMethod;
import com.loudsight.introspection.model.IntrospectedParameter;
import com.loudsight.introspection.model.IntrospectedTypeRef;
import com.loudsight.introspection.fixtures.processor.SampleContract;
import com.loudsight.introspection.fixtures.processor.SampleContractMeta;
import com.loudsight.introspection.fixtures.processor.SimpleRecord;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InterfaceMetaGenerationTest {

    private static final class Implementation implements SampleContract {
        private final List<Object> calls = new ArrayList<>();

        @Override
        public @Nullable SimpleRecord find(String id) {
            calls.add(id);
            return null;
        }

        @Override
        public List<String> search(String query, int limit) {
            return List.of(query + ":" + limit);
        }

        @Override
        public void store(Map<String, List<Integer>> values, String... tags) {
            calls.add(values);
            calls.add(List.of(tags));
        }

        @Override
        public long count() {
            return 1L;
        }

        @Override
        public long count(String prefix) {
            return 2L;
        }

        @Override
        public byte[] unscoped(boolean flag) {
            return new byte[] {(byte) (flag ? 1 : 0)};
        }
    }

    private static IntrospectedMethod<SampleContract, ?> method(String name, int parameterCount) {
        return SampleContractMeta.getInstance().getMethods().stream()
                .filter(it -> it.name().equals(name) && it.parameters().size() == parameterCount)
                .findFirst()
                .orElseThrow();
    }

    @Test
    void listsOwnAndInheritedInstanceMethods() {
        var names = SampleContractMeta.getInstance().getMethods().stream()
                .map(IntrospectedMethod::name)
                .sorted()
                .toList();

        assertEquals(List.of("count", "count", "find", "search", "store", "unscoped"), names);
        assertEquals(SampleContract.class.getName(), SampleContractMeta.getInstance().getTypeName());
        assertEquals(SampleContract.class, SampleContractMeta.getInstance().getTypeClass());
        assertSame(SampleContractMeta.getInstance(), MetaRepository.getInstance().getMeta(SampleContract.class));
    }

    @Test
    void recordsParameterNamesAndGenericTypes() {
        var search = method("search", 2);
        assertEquals(List.of("query", "limit"), search.parameters().stream().map(IntrospectedParameter::name).toList());
        assertEquals(int.class, search.parameters().get(1).parameterType());
        assertEquals(List.class, search.returnType());
        assertEquals(List.of(IntrospectedTypeRef.of(String.class)), search.genericReturnType().typeArguments());

        var store = method("store", 2);
        assertEquals("java.util.Map<java.lang.String,java.util.List<java.lang.Integer>>",
                store.parameters().get(0).genericType().typeName());
        assertEquals(String[].class, store.parameters().get(1).parameterType());
        assertEquals(void.class, store.returnType());

        assertEquals(SimpleRecord.class, method("find", 1).returnType());
    }

    @Test
    void recordsTheScopeOfEachMethod() {
        assertEquals(Optional.of("items:read"), method("search", 2).scope());
        assertEquals(Optional.of("items:write"), method("store", 2).scope());
        assertEquals(Optional.of("base:read"), method("find", 1).scope());
        assertEquals(Optional.empty(), method("unscoped", 1).scope());
    }

    @Test
    void invokersCallTheirOwnMethod() {
        var target = new Implementation();

        assertEquals(List.of("a:3"), method("search", 2).invoke(target, "a", 3));
        assertEquals(1L, method("count", 0).invoke(target));
        assertEquals(2L, method("count", 1).invoke(target, "x"));
        assertArrayEquals(new byte[] {1}, (byte[]) method("unscoped", 1).invoke(target, true));
        assertNull(method("find", 1).invoke(target, "id-1"));
        assertNull(method("store", 2).invoke(target, Map.of(), new String[] {"t"}));
        assertEquals(List.of("id-1", Map.of(), List.of("t")), target.calls);
    }

    @Test
    void invokerRejectsWrongArguments() {
        var search = method("search", 2);
        var target = new Implementation();

        assertThrows(IllegalArgumentException.class, () -> search.invoke(target, "a"));
        assertThrows(ClassCastException.class, () -> search.invoke(target, 1, 2));
    }

    @Test
    void interfaceHasNoSchemaAndCannotBeInstantiated() throws IOException {
        assertThrows(ClassNotFoundException.class, () -> Class.forName(SampleContract.class.getName() + "Schema"));
        for (String file : List.of("introspect-types.index", "introspect-schemas.tsv")) {
            try (var in = SampleContract.class.getResourceAsStream("/META-INF/" + file)) {
                var text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                assertTrue(text.contains("SimpleClass"), file);
                assertFalse(text.contains("Contract"), file);
            }
        }
        assertThrows(UnsupportedOperationException.class,
                () -> SampleContractMeta.getInstance().newInstance());
    }

    @Test
    void rejectsWhatTheMetadataCannotRepresent(@TempDir Path out) {
        assertCompileError(out, "void a(java.util.List<?> values);", "unsupported type");
        assertCompileError(out, "<T> T a();", "cannot be generic");
        assertCompileError(out, "java.util.List<String>[] a();", "unsupported type");
        assertCompileError(out, "void a() throws java.io.IOException;", "checked exception");
        assertCompileError(out, "@com.loudsight.introspection.annotation.RequiresScope(\" \") void a();", "blank");
    }

    @Test
    void rejectsGenericAndNestedInterfacesAndForeignClazz(@TempDir Path out) {
        assertErrors(out, "@Introspect(clazz = Bad.class) public interface Bad<T> { }", "cannot be generic");
        assertErrors(out, "public class Bad { @Introspect(clazz = In.class) public interface In { } }",
                "top-level");
        assertErrors(out, "@Introspect(clazz = String.class) public interface Bad { }", "must name that interface");
    }

    private static void assertCompileError(Path out, String member, String expected) {
        assertErrors(out, "@Introspect(clazz = Bad.class) public interface Bad { " + member + " }", expected);
    }

    private static void assertErrors(Path out, String declaration, String expected) {
        var source = "import com.loudsight.introspection.annotation.Introspect;\n" + declaration;
        var file = new SimpleJavaFileObject(URI.create("string:///Bad.java"), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return source;
            }
        };
        assertTrue(Files.isDirectory(out));
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        var task = ToolProvider.getSystemJavaCompiler().getTask(null, null, diagnostics,
                List.of("-proc:only", "-d", out.toString(), "-s", out.toString(),
                        "-classpath", System.getProperty("java.class.path"),
                        // by name: referring to the class would need its compile-only annotations
                        "-processor", "com.loudsight.introspection.processor.processors.IntrospectAnnotationProcessor"),
                null, List.of(file));

        assertFalse(task.call(), declaration);
        var errors = diagnostics.getDiagnostics().stream()
                .filter(it -> it.getKind() == Diagnostic.Kind.ERROR)
                .map(it -> it.getMessage(null))
                .collect(Collectors.joining("\n"));
        assertTrue(errors.contains(expected), errors);
    }
}
