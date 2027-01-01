package com.loudsight.introspection;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Compiles the README's quick start with {@code -proc:full}, runs it and compares what it prints. */
public class ReadmeQuickStartTest {

    private static final PrintStream STANDARD_OUT = System.out;

    private static final Pattern BLOCK =
            Pattern.compile("<!-- quickstart: (\\S+) -->\\R```\\w+\\R(.*?)```", Pattern.DOTALL);

    @Test
    public void quickStartCompilesRunsAndPrintsWhatItSays(@TempDir Path directory) throws Exception {
        Map<String, String> blocks = new LinkedHashMap<>();
        var matcher = BLOCK.matcher(Files.readString(Path.of("..", "README.md")));
        while (matcher.find()) {
            blocks.put(matcher.group(1), matcher.group(2));
        }
        String expected = Objects.requireNonNull(blocks.remove("output"), "README has no output block");

        var classes = Files.createDirectory(directory.resolve("classes"));
        var arguments = new ArrayList<>(List.of("-proc:full", "-d", classes.toString(),
                "-classpath", System.getProperty("java.class.path")));
        for (var block : blocks.entrySet()) {
            arguments.add(write(directory.resolve(block.getKey()), block.getValue()));
        }
        var errors = new ByteArrayOutputStream();
        int status = ToolProvider.getSystemJavaCompiler()
                .run(null, null, errors, arguments.toArray(String[]::new));
        assertEquals(0, status, errors.toString(StandardCharsets.UTF_8));

        assertEquals(expected.lines().toList(), run(classes).lines().toList());
    }

    private static String write(Path file, String source) throws IOException {
        var parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        return Files.writeString(file, source).toString();
    }

    private static String run(Path classes) throws Exception {
        var output = new ByteArrayOutputStream();
        try (var loader = new URLClassLoader(new URL[] {classes.toUri().toURL()},
                     Thread.currentThread().getContextClassLoader());
             var captured = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(captured);
            loader.loadClass("com.example.Main")
                    .getMethod("main", String[].class)
                    .invoke(null, (Object) new String[0]);
        } finally {
            System.setOut(STANDARD_OUT);
        }
        return output.toString(StandardCharsets.UTF_8);
    }
}
