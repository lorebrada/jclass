package io.github.lorebrada.jclass;

import java.util.ArrayList;
import java.util.List;

/** Field and method descriptors (JVMS 4.3), turned into Java source syntax. */
public final class Descriptors {
    private Descriptors() {}

    public record MethodType(List<String> parameters, String returnType) {}

    /** {@code [Ljava/lang/String;} becomes {@code java.lang.String[]}. */
    public static String fieldType(String descriptor) {
        Parser p = new Parser(descriptor);
        String t = p.type(false);
        p.end();
        return t;
    }

    /** {@code (I[J)Ljava/lang/String;} becomes {@code (int, long[])} returning {@code java.lang.String}. */
    public static MethodType methodType(String descriptor) {
        Parser p = new Parser(descriptor);
        p.expect('(');
        List<String> params = new ArrayList<>();
        while (p.peek() != ')') {
            params.add(p.type(false));
        }
        p.expect(')');
        String ret = p.type(true);
        p.end();
        return new MethodType(List.copyOf(params), ret);
    }

    private static final class Parser {
        private final String s;
        private int i;

        Parser(String s) {
            this.s = s;
        }

        private ClassFormatException error() {
            return new ClassFormatException("malformed descriptor \"" + s + "\"");
        }

        char peek() {
            if (i >= s.length()) {
                throw error();
            }
            return s.charAt(i);
        }

        void expect(char c) {
            if (peek() != c) {
                throw error();
            }
            i++;
        }

        void end() {
            if (i != s.length()) {
                throw error();
            }
        }

        String type(boolean allowVoid) {
            int dims = 0;
            while (peek() == '[') {
                dims++;
                i++;
            }
            if (dims > 255) {
                throw error();
            }
            char c = peek();
            i++;
            String base = switch (c) {
                case 'B' -> "byte";
                case 'C' -> "char";
                case 'D' -> "double";
                case 'F' -> "float";
                case 'I' -> "int";
                case 'J' -> "long";
                case 'S' -> "short";
                case 'Z' -> "boolean";
                case 'V' -> {
                    if (!allowVoid || dims > 0) {
                        throw error();
                    }
                    yield "void";
                }
                case 'L' -> {
                    int semi = s.indexOf(';', i);
                    if (semi <= i) {
                        throw error();
                    }
                    String name = s.substring(i, semi).replace('/', '.');
                    i = semi + 1;
                    yield name;
                }
                default -> throw error();
            };
            return base + "[]".repeat(dims);
        }
    }
}
