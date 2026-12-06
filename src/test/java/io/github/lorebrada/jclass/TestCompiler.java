package io.github.lorebrada.jclass;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.spi.ToolProvider;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;

/** Compiles Java source with the JDK's own compiler, for tests. */
final class TestCompiler {
    private TestCompiler() {}

    /** Compile one source file; returns every generated class file, keyed by binary name. */
    static Map<String, byte[]> compile(String className, String source) {
        try {
            Path dir = Files.createTempDirectory("jclass-test");
            Path src = dir.resolve(className + ".java");
            Files.writeString(src, source);
            Path out = dir.resolve("classes");
            Files.createDirectories(out);
            JavaCompiler javac = javax.tools.ToolProvider.getSystemJavaCompiler();
            ByteArrayOutputStream errors = new ByteArrayOutputStream();
            int status = javac.run(null, null, errors, "--release", "21", "-d", out.toString(), src.toString());
            if (status != 0) {
                throw new AssertionError("javac failed:\n" + errors.toString(StandardCharsets.UTF_8));
            }
            Map<String, byte[]> classes = new TreeMap<>();
            try (Stream<Path> files = Files.walk(out)) {
                for (Path p : files.filter(p -> p.toString().endsWith(".class")).toList()) {
                    String name = out.relativize(p).toString().replace(java.io.File.separatorChar, '.');
                    classes.put(name.substring(0, name.length() - ".class".length()), Files.readAllBytes(p));
                }
            }
            return classes;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Compile and return the bytes of the named top-level class. */
    static byte[] compileOne(String className, String source) {
        return compile(className, source).get(className);
    }

    /** Run javap from the running JDK and return what it prints. */
    static String javap(String... args) {
        ToolProvider javap = ToolProvider.findFirst("javap").orElseThrow();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int status = javap.run(new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8), args);
        if (status != 0) {
            throw new AssertionError("javap failed: " + err.toString(StandardCharsets.UTF_8));
        }
        return out.toString(StandardCharsets.UTF_8);
    }

    /** Write bytes to a temporary .class file. */
    static Path writeTemp(String name, byte[] bytes) {
        try {
            Path dir = Files.createTempDirectory("jclass-test");
            Path p = dir.resolve(name + ".class");
            Files.write(p, bytes);
            return p;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
