package io.github.lorebrada.jclass;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.lang.reflect.Method;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ClassWriterTest {
    /** Defines classes from bytes, so a written class can be loaded and run by the JVM. */
    private static final class Loader extends ClassLoader {
        Class<?> define(String name, byte[] bytes) {
            return defineClass(name, bytes, 0, bytes.length);
        }
    }

    @Test
    void everyClassInJavaBaseIsWrittenBackByteForByte() throws IOException {
        FileSystem jrt = FileSystems.getFileSystem(URI.create("jrt:/"));
        List<Path> files;
        try (Stream<Path> walk = Files.walk(jrt.getPath("/modules/java.base"))) {
            files = walk.filter(p -> p.toString().endsWith(".class")).toList();
        }
        long bytes = 0;
        List<String> different = new ArrayList<>();
        for (Path file : files) {
            byte[] original = Files.readAllBytes(file);
            byte[] written = ClassWriter.write(ClassReader.parse(original));
            if (!java.util.Arrays.equals(original, written)) {
                different.add(file.toString());
            }
            bytes += original.length;
        }
        if (!different.isEmpty()) {
            fail(different.size() + " classes differ, such as " + different.get(0));
        }
        assertTrue(files.size() > 3000);
        System.out.printf("java.base: %d classes, %d bytes, written back identically%n", files.size(), bytes);
    }

    @Test
    void compiledLanguageFeaturesRoundTrip() {
        Map<String, byte[]> classes = TestCompiler.compile("Features", """
                import java.util.*;
                import java.util.function.*;
                public class Features {
                    static final long BIG = Long.MIN_VALUE;
                    static final double NAN = Double.NaN;
                    static final String NUL = "a\\u0000b\\uD83D\\uDE00c\\u00e9";
                    sealed interface Shape permits Circle, Square {}
                    record Circle(double r) implements Shape {}
                    record Square(double s) implements Shape {}
                    static double area(Shape s) {
                        return switch (s) {
                            case Circle c -> Math.PI * c.r() * c.r();
                            case Square q -> q.s() * q.s();
                        };
                    }
                    static String concat(int a, String b) { return a + ":" + b; }
                    static int sum(List<Integer> xs) { return xs.stream().mapToInt(Integer::intValue).sum(); }
                    static int tryIt(int x) {
                        try { return 10 / x; } catch (ArithmeticException e) { return -1; } finally { x++; }
                    }
                }
                """);
        assertTrue(classes.size() >= 4);
        for (var e : classes.entrySet()) {
            assertArrayEquals(e.getValue(), ClassWriter.write(ClassReader.parse(e.getValue())), e.getKey());
        }
    }

    /** Change a string constant, write the class, and let the JVM load and run it. */
    @Test
    void anEditedClassLoadsAndRuns() throws Exception {
        byte[] original = TestCompiler.compile("Greeter", """
                public class Greeter {
                    public static String greet() { return "hello"; }
                }
                """).get("Greeter");
        ClassFile cf = ClassReader.parse(original);
        ConstantPool cp = cf.constantPool();
        int index = -1;
        for (int i = 1; i < cp.size(); i++) {
            if (cp.entry(i) instanceof Constant.Utf8 u && u.value().equals("hello")) {
                index = i;
            }
        }
        assertTrue(index > 0);
        // Non-ASCII, a null character and a character outside the BMP exercise modified UTF-8.
        String replacement = "héllo \u0000 ☃ 😀";
        ClassFile edited = new ClassFile(cf.minorVersion(), cf.majorVersion(), cp.with(index, new Constant.Utf8(replacement)),
                cf.accessFlags(), cf.thisClass(), cf.superClass(), cf.interfaces(), cf.fields(), cf.methods(),
                cf.attributes());
        byte[] written = ClassWriter.write(edited);
        Method greet = new Loader().define("Greeter", written).getMethod("greet");
        assertEquals(replacement, greet.invoke(null));
    }

    /** Drop the line number tables from every method; the class still loads and runs. */
    @Test
    void attributesCanBeRemoved() throws Exception {
        byte[] original = TestCompiler.compile("Fib", """
                public class Fib {
                    public static long fib(int n) { long a = 0, b = 1; for (int i = 0; i < n; i++) { long t = a + b; a = b; b = t; } return a; }
                }
                """).get("Fib");
        ClassFile cf = ClassReader.parse(original);
        List<Member> methods = new ArrayList<>();
        for (Member m : cf.methods()) {
            List<Attribute> attrs = new ArrayList<>();
            for (Attribute a : m.attributes()) {
                if (a instanceof Attribute.Code c) {
                    List<Attribute> inner = c.attributes().stream()
                            .filter(x -> !(x instanceof Attribute.LineNumberTable)).toList();
                    attrs.add(new Attribute.Code(c.maxStack(), c.maxLocals(), c.code(), c.exceptionTable(), inner));
                } else {
                    attrs.add(a);
                }
            }
            methods.add(new Member(m.accessFlags(), m.nameIndex(), m.descriptorIndex(), attrs));
        }
        ClassFile stripped = new ClassFile(cf.minorVersion(), cf.majorVersion(), cf.constantPool(), cf.accessFlags(),
                cf.thisClass(), cf.superClass(), cf.interfaces(), cf.fields(), methods, cf.attributes());
        byte[] written = ClassWriter.write(stripped);
        assertTrue(written.length < original.length);
        assertTrue(Disassembler.disassemble(ClassReader.parse(written), true).contains("fib(int)"));
        Method fib = new Loader().define("Fib", written).getMethod("fib", int.class);
        assertEquals(12586269025L, fib.invoke(null, 50));
    }

    @Test
    void modifiedUtf8RoundTrips() {
        for (String s : new String[] {"", "plain", "\u0000", "é", "☃", "😀", "a\u0000߿ࠀ￿"}) {
            ByteWriter w = new ByteWriter();
            w.modifiedUtf8(s);
            assertEquals(s, new ByteReader(w.toByteArray()).modifiedUtf8());
        }
        ByteWriter w = new ByteWriter();
        w.modifiedUtf8("\u0000");
        assertArrayEquals(new byte[] {0, 2, (byte) 0xC0, (byte) 0x80}, w.toByteArray());
    }

    @Test
    void replacingAConstantChecksTheResult() {
        byte[] bytes = TestCompiler.compile("K", "public class K { static final long X = 7L; }").get("K");
        ConstantPool cp = ClassReader.parse(bytes).constantPool();
        int classIndex = -1;
        int longIndex = -1;
        for (int i = 1; i < cp.size(); i++) {
            if (cp.entry(i) instanceof Constant.ClassRef && classIndex < 0) {
                classIndex = i;
            }
            if (cp.entry(i) instanceof Constant.LongConst) {
                longIndex = i;
            }
        }
        int ci = classIndex;
        int li = longIndex;
        assertThrows(ClassFormatException.class, () -> cp.with(ci, new Constant.ClassRef(ci)));
        assertThrows(IllegalArgumentException.class, () -> cp.with(li, new Constant.IntegerConst(1)));
        assertEquals(new Constant.LongConst(8), cp.with(li, new Constant.LongConst(8)).get(li));
    }
}
