package io.github.lorebrada.jclass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Compares the decoder with the JDK's own disassembler, javap: for every method of every class,
 * both must find the same instructions at the same offsets.
 */
class JavapCrossCheckTest {
    /** An instruction line in {@code javap -c} output: offset, colon, a mnemonic. */
    private static final Pattern LINE = Pattern.compile("^\\s+(\\d+): ([a-z][a-z0-9_]*)");

    private static List<String> fromJavap(String output) {
        List<String> out = new ArrayList<>();
        for (String line : output.split("\\R")) {
            Matcher m = LINE.matcher(line);
            if (m.find()) {
                out.add(m.group(1) + ":" + m.group(2));
            }
        }
        return out;
    }

    private static List<String> fromDecoder(byte[] bytes) {
        ClassFile cf = ClassReader.parse(bytes);
        List<String> out = new ArrayList<>();
        for (Member m : cf.methods()) {
            m.code().ifPresent(code -> {
                for (Instruction insn : BytecodeDecoder.decode(code.code())) {
                    String mn = insn.opcode().mnemonic() + (insn.wide() ? "_w" : "");
                    out.add(insn.offset() + ":" + mn);
                }
            });
        }
        return out;
    }

    private static final String CORPUS = """
            import java.util.*;
            import java.util.function.*;

            public class Corpus {
                enum Color { RED, GREEN, BLUE }

                record Point(int x, int y) {}

                sealed interface Shape permits Circle, Square {}
                record Circle(double r) implements Shape {}
                record Square(double s) implements Shape {}

                static int dense(int x) {
                    switch (x) { case 1: return 10; case 2: return 20; case 3: return 30; default: return 0; }
                }

                static int sparse(int x) {
                    switch (x) { case -100000: return 1; case 0: return 2; case 99999: return 3; default: return 4; }
                }

                static String strings(String s) {
                    return switch (s) { case "a" -> "A"; case "bb" -> "BB"; default -> s + "!"; };
                }

                static double area(Shape s) {
                    return switch (s) {
                        case Circle c -> Math.PI * c.r() * c.r();
                        case Square q -> q.s() * q.s();
                    };
                }

                static String color(Color c) {
                    return switch (c) { case RED -> "r"; case GREEN -> "g"; case BLUE -> "b"; };
                }

                static long loops(int n) {
                    long acc = 0;
                    for (int i = 0; i < n; i++) {
                        if (i %% 3 == 0) continue;
                        for (int j = i; j > 0; j >>= 1) acc += j;
                    }
                    do { acc--; } while (acc > 1000);
                    return acc;
                }

                static int exceptions(int[] a) {
                    try {
                        return a[0] / a[1];
                    } catch (ArithmeticException | ArrayIndexOutOfBoundsException e) {
                        return -1;
                    } finally {
                        a = null;
                    }
                }

                synchronized void locked() {
                    synchronized (this) { notifyAll(); }
                }

                static Object arrays() {
                    int[] a = new int[3];
                    String[][] s = new String[2][5];
                    long[][][] l = new long[1][2][3];
                    a[0] = s.length + l.length;
                    return a;
                }

                static Supplier<List<String>> lambdas(String prefix) {
                    Function<String, String> f = x -> prefix + x;
                    BiFunction<Integer, Integer, Integer> add = Integer::sum;
                    return () -> List.of(f.apply("a"), String.valueOf(add.apply(1, 2)));
                }

                static Object instanceOf(Object o) {
                    if (o instanceof Point(int x, int y) && x > y) return x;
                    if (o instanceof String s && !s.isEmpty()) return s.charAt(0);
                    return null;
                }

                static double numbers(byte b, short s, char c, int i, long l, float f, double d) {
                    i += 200; i -= 129; i++;
                    l = l << 3 | l >>> 2;
                    f = (float) d * f;
                    return b + s + c + i + l + f + d + 3.0e300 + 123456L + 70000;
                }

                static int manyLocals() {
                    int v0 = 0, v1 = 1, v2 = 2, v3 = 3, v4 = 4, v5 = 5, v6 = 6, v7 = 7;
                    long[] spill = new long[1];
                    %s
                    w299 += 1000;
                    return w299 + w250;
                }
            }
            """;

    private static String corpusSource() {
        StringBuilder locals = new StringBuilder();
        for (int i = 0; i < 300; i++) {
            locals.append("int w").append(i).append(" = ").append(i).append("; ");
        }
        return CORPUS.formatted(locals);
    }

    @Test
    void agreesWithJavapOnACorpusOfLanguageFeatures() {
        Map<String, byte[]> classes = TestCompiler.compile("Corpus", corpusSource());
        assertEquals(6, classes.size(), "nested classes are compiled too: " + classes.keySet());
        int instructions = 0;
        boolean sawWide = false;
        for (Map.Entry<String, byte[]> e : classes.entrySet()) {
            Path file = TestCompiler.writeTemp(e.getKey(), e.getValue());
            List<String> expected = fromJavap(TestCompiler.javap("-c", "-p", file.toString()));
            List<String> actual = fromDecoder(e.getValue());
            assertEquals(expected, actual, e.getKey());
            instructions += actual.size();
            sawWide |= actual.stream().anyMatch(s -> s.endsWith(":iinc_w") || s.endsWith(":istore_w"));
        }
        assertTrue(instructions > 1000, "corpus has " + instructions + " instructions");
        assertTrue(sawWide, "the corpus exercises wide");
    }

    @Test
    void agreesWithJavapOnJdkClasses() {
        String[] names = {
            "java.lang.String",
            "java.lang.Integer",
            "java.lang.invoke.MethodHandles",
            "java.util.HashMap",
            "java.util.ArrayList",
            "java.util.concurrent.ConcurrentHashMap",
            "java.util.regex.Pattern",
            "java.math.BigInteger",
            "java.math.BigDecimal",
            "java.time.LocalDate",
            "java.util.stream.Collectors",
            "java.util.Formatter",
        };
        for (String name : names) {
            byte[] bytes;
            try {
                bytes = Main.readInput(name);
            } catch (java.io.IOException ex) {
                throw new AssertionError(ex);
            }
            List<String> expected = fromJavap(TestCompiler.javap("-c", "-p", name));
            List<String> actual = fromDecoder(bytes);
            assertEquals(expected.size(), actual.size(), name);
            assertEquals(expected, actual, name);
        }
    }
}
