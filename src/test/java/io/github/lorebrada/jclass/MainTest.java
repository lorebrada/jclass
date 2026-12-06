package io.github.lorebrada.jclass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MainTest {
    private record Result(int status, String out, String err) {}

    private static Result run(String... args) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int status = Main.run(args, new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        return new Result(status, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    @Test
    void disassemblesAFile() {
        byte[] bytes = TestCompiler.compileOne("Hello", """
                public class Hello {
                    public static void main(String[] args) {
                        System.out.println("hello, world");
                    }
                }
                """);
        Path file = TestCompiler.writeTemp("Hello", bytes);
        Result r = run(file.toString());
        assertEquals(0, r.status(), r.err());
        assertTrue(r.out().contains("public static void main(java.lang.String[]);"), r.out());
        assertTrue(r.out().contains("// Field java/lang/System.out:Ljava/io/PrintStream;"), r.out());
        assertTrue(r.out().contains("// String hello, world"), r.out());
    }

    @Test
    void verboseModePrintsTheConstantPool() {
        Result r = run("-v", "java.lang.Object");
        assertEquals(0, r.status(), r.err());
        assertTrue(r.out().contains("Constant pool:"), r.out());
        assertTrue(r.out().contains("major version:"), r.out());
        assertTrue(r.out().contains("public class java.lang.Object {"), r.out());
    }

    @Test
    void reportsErrors() {
        assertEquals(2, run().status());
        assertEquals(2, run("--frobnicate").status());
        Result missing = run("no.such.Klass");
        assertEquals(1, missing.status());
        assertTrue(missing.err().contains("no.such.Klass"));
        Path junk = TestCompiler.writeTemp("Junk", new byte[] {1, 2, 3, 4, 5});
        Result bad = run(junk.toString());
        assertEquals(1, bad.status());
        assertTrue(bad.err().contains("not a class file"), bad.err());
    }
}
