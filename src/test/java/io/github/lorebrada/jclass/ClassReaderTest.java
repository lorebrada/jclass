package io.github.lorebrada.jclass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ClassReaderTest {
    private static final String SAMPLE = """
            import java.util.List;
            import java.util.function.IntSupplier;

            public final class Sample implements Comparable<Sample>, Runnable {
                public static final int ANSWER = 42;
                static final long BIG = 123456789012L;
                static final String TRICKY = "a\\u0000b\\uD83D\\uDE00\\n";
                private double weight = 1.5;
                static final List<String> NAMES = List.of("a", "b");

                public static int add(int a, int b) {
                    return a + b;
                }

                static long big() {
                    return BIG * 2;
                }

                static IntSupplier lambda(int x) {
                    return () -> x + 1;
                }

                static String concat(String a, int b) {
                    return a + b;
                }

                static int[][] grid() {
                    return new int[3][4];
                }

                static int safeDiv(int a, int b) {
                    try {
                        return a / b;
                    } catch (ArithmeticException e) {
                        return 0;
                    } finally {
                        weightless();
                    }
                }

                static void weightless() {}

                static int sum(int... xs) {
                    int s = 0;
                    for (int x : xs) s += x;
                    return s;
                }

                public int compareTo(Sample o) {
                    return Double.compare(weight, o.weight);
                }

                public void run() {}
            }
            """;

    private static ClassFile sample() {
        return ClassReader.parse(TestCompiler.compileOne("Sample", SAMPLE));
    }

    private static Member method(ClassFile cf, String name) {
        return cf.methods().stream()
                .filter(m -> m.name(cf.constantPool()).equals(name))
                .findFirst()
                .orElseThrow();
    }

    private static List<String> mnemonics(Member m) {
        return BytecodeDecoder.decode(m.code().orElseThrow().code()).stream()
                .map(i -> i.opcode().mnemonic())
                .toList();
    }

    @Test
    void readsTheClassHeader() {
        ClassFile cf = sample();
        assertEquals(65, cf.majorVersion());
        assertEquals(21, cf.javaRelease());
        assertEquals("Sample", cf.name());
        assertEquals("java/lang/Object", cf.superName().orElseThrow());
        assertEquals(List.of("java/lang/Comparable", "java/lang/Runnable"), cf.interfaceNames());
        assertEquals("Sample.java", cf.sourceFile().orElseThrow());
        assertEquals("ACC_PUBLIC, ACC_FINAL, ACC_SUPER",
                AccessFlags.names(cf.accessFlags(), AccessFlags.Kind.CLASS));
    }

    @Test
    void readsFieldsAndConstantValues() {
        ClassFile cf = sample();
        ConstantPool cp = cf.constantPool();
        Member answer = cf.fields().get(0);
        assertEquals("ANSWER", answer.name(cp));
        assertEquals("I", answer.descriptor(cp));
        Attribute.ConstantValue cv = (Attribute.ConstantValue) answer.attributes().get(0);
        assertEquals(new Constant.IntegerConst(42), cp.get(cv.valueIndex()));
        assertEquals("public static final", AccessFlags.keywords(answer.accessFlags(), AccessFlags.Kind.FIELD));
    }

    @Test
    void decodesModifiedUtf8() {
        ConstantPool cp = sample().constantPool();
        String expected = "a\u0000b😀\n";
        boolean found = false;
        for (int i = 1; i < cp.size(); i++) {
            if (cp.isUsable(i) && cp.get(i) instanceof Constant.Utf8 u && u.value().equals(expected)) {
                found = true;
            }
        }
        assertTrue(found, "the string with a null character and an emoji is in the pool");
    }

    @Test
    void eightByteConstantsTakeTwoSlots() {
        ConstantPool cp = sample().constantPool();
        int longs = 0;
        for (int i = 1; i < cp.size(); i++) {
            if (cp.isUsable(i) && cp.get(i) instanceof Constant.LongConst) {
                int next = i + 1;
                assertTrue(!cp.isUsable(next), "the slot after a long is unusable");
                assertThrows(ClassFormatException.class, () -> cp.get(next));
                longs++;
            }
        }
        assertTrue(longs >= 1);
    }

    @Test
    void decodesMethodBodies() {
        ClassFile cf = sample();
        assertEquals(List.of("iload_0", "iload_1", "iadd", "ireturn"), mnemonics(method(cf, "add")));
        assertTrue(mnemonics(method(cf, "big")).contains("ldc2_w"));
        assertTrue(mnemonics(method(cf, "lambda")).contains("invokedynamic"));
        assertTrue(mnemonics(method(cf, "concat")).contains("invokedynamic"));
        assertTrue(mnemonics(method(cf, "grid")).contains("multianewarray"));
    }

    @Test
    void readsExceptionTables() {
        ClassFile cf = sample();
        Attribute.Code code = method(cf, "safeDiv").code().orElseThrow();
        List<Attribute.ExceptionHandler> table = code.exceptionTable();
        assertTrue(table.size() >= 2);
        assertEquals("java/lang/ArithmeticException", cf.constantPool().className(table.get(0).catchType()));
        assertTrue(table.stream().anyMatch(h -> h.catchType() == 0), "finally adds a catch-all handler");
    }

    @Test
    void lambdasNeedBootstrapMethods() {
        ClassFile cf = sample();
        Attribute.BootstrapMethods bsm = cf.attributes().stream()
                .filter(a -> a instanceof Attribute.BootstrapMethods)
                .map(a -> (Attribute.BootstrapMethods) a)
                .findFirst()
                .orElseThrow();
        assertEquals(2, bsm.methods().size());
        String text = Disassembler.disassemble(cf, false);
        assertTrue(text.contains("// InvokeDynamic #0:getAsInt:(I)Ljava/util/function/IntSupplier;"), text);
        assertTrue(text.contains("// InvokeDynamic #1:makeConcatWithConstants:"), text);
    }

    @Test
    void rendersJavaSignatures() {
        ClassFile cf = sample();
        assertEquals("public static int add(int, int)", Disassembler.methodHeader(cf, method(cf, "add")));
        assertEquals("static int sum(int...)", Disassembler.methodHeader(cf, method(cf, "sum")));
        assertEquals("public Sample()", Disassembler.methodHeader(cf, method(cf, "<init>")));
        assertEquals("static {}", Disassembler.methodHeader(cf, method(cf, "<clinit>")));
    }

    @Test
    void rejectsMalformedInput() {
        byte[] good = TestCompiler.compileOne("Sample", SAMPLE);

        byte[] badMagic = good.clone();
        badMagic[0] = 0;
        assertThrows(ClassFormatException.class, () -> ClassReader.parse(badMagic));

        for (int cut : new int[] {3, 10, good.length / 2, good.length - 1}) {
            byte[] truncated = Arrays.copyOf(good, cut);
            assertThrows(ClassFormatException.class, () -> ClassReader.parse(truncated), "cut at " + cut);
        }

        byte[] extra = Arrays.copyOf(good, good.length + 1);
        assertThrows(ClassFormatException.class, () -> ClassReader.parse(extra));
    }

    @Test
    void descriptorsBecomeJavaTypes() {
        assertEquals("int", Descriptors.fieldType("I"));
        assertEquals("java.lang.String[][]", Descriptors.fieldType("[[Ljava/lang/String;"));
        Descriptors.MethodType t = Descriptors.methodType("(I[JLjava/util/List;)V");
        assertEquals(List.of("int", "long[]", "java.util.List"), t.parameters());
        assertEquals("void", t.returnType());
        for (String bad : new String[] {"V", "[V", "Ljava/lang/String", "(I", "(I)", "II", "", "Q"}) {
            assertThrows(ClassFormatException.class, () -> {
                if (bad.startsWith("(")) {
                    Descriptors.methodType(bad);
                } else {
                    Descriptors.fieldType(bad);
                }
            }, bad);
        }
    }
}
