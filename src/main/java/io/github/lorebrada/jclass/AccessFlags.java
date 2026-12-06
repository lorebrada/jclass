package io.github.lorebrada.jclass;

import java.util.ArrayList;
import java.util.List;

/**
 * Access flags (JVMS 4.1, 4.5, 4.6). The same bit means different things on a class, a field and a
 * method: 0x0020 is ACC_SUPER on a class and ACC_SYNCHRONIZED on a method, and 0x0040 is
 * ACC_VOLATILE on a field and ACC_BRIDGE on a method.
 */
public final class AccessFlags {
    public enum Kind {
        CLASS,
        FIELD,
        METHOD
    }

    private record Flag(int mask, String name, String keyword) {}

    private static final List<Flag> CLASS = List.of(
            new Flag(0x0001, "ACC_PUBLIC", "public"),
            new Flag(0x0010, "ACC_FINAL", "final"),
            new Flag(0x0020, "ACC_SUPER", null),
            new Flag(0x0200, "ACC_INTERFACE", null),
            new Flag(0x0400, "ACC_ABSTRACT", "abstract"),
            new Flag(0x1000, "ACC_SYNTHETIC", null),
            new Flag(0x2000, "ACC_ANNOTATION", null),
            new Flag(0x4000, "ACC_ENUM", null),
            new Flag(0x8000, "ACC_MODULE", null));

    private static final List<Flag> FIELD = List.of(
            new Flag(0x0001, "ACC_PUBLIC", "public"),
            new Flag(0x0002, "ACC_PRIVATE", "private"),
            new Flag(0x0004, "ACC_PROTECTED", "protected"),
            new Flag(0x0008, "ACC_STATIC", "static"),
            new Flag(0x0010, "ACC_FINAL", "final"),
            new Flag(0x0040, "ACC_VOLATILE", "volatile"),
            new Flag(0x0080, "ACC_TRANSIENT", "transient"),
            new Flag(0x1000, "ACC_SYNTHETIC", null),
            new Flag(0x4000, "ACC_ENUM", null));

    private static final List<Flag> METHOD = List.of(
            new Flag(0x0001, "ACC_PUBLIC", "public"),
            new Flag(0x0002, "ACC_PRIVATE", "private"),
            new Flag(0x0004, "ACC_PROTECTED", "protected"),
            new Flag(0x0008, "ACC_STATIC", "static"),
            new Flag(0x0010, "ACC_FINAL", "final"),
            new Flag(0x0020, "ACC_SYNCHRONIZED", "synchronized"),
            new Flag(0x0040, "ACC_BRIDGE", null),
            new Flag(0x0080, "ACC_VARARGS", null),
            new Flag(0x0100, "ACC_NATIVE", "native"),
            new Flag(0x0400, "ACC_ABSTRACT", "abstract"),
            new Flag(0x0800, "ACC_STRICT", "strictfp"),
            new Flag(0x1000, "ACC_SYNTHETIC", null));

    private AccessFlags() {}

    private static List<Flag> table(Kind kind) {
        return switch (kind) {
            case CLASS -> CLASS;
            case FIELD -> FIELD;
            case METHOD -> METHOD;
        };
    }

    public static final int ACC_STATIC = 0x0008;
    public static final int ACC_INTERFACE = 0x0200;
    public static final int ACC_ABSTRACT = 0x0400;
    public static final int ACC_NATIVE = 0x0100;

    /** Flag names, as in {@code ACC_PUBLIC, ACC_STATIC}. Unknown bits are shown in hex. */
    public static String names(int flags, Kind kind) {
        List<String> out = new ArrayList<>();
        int known = 0;
        for (Flag f : table(kind)) {
            known |= f.mask();
            if ((flags & f.mask()) != 0) {
                out.add(f.name());
            }
        }
        if ((flags & ~known) != 0) {
            out.add(String.format("0x%04x", flags & ~known));
        }
        return String.join(", ", out);
    }

    /** Java source modifiers, as in {@code public static final}. */
    public static String keywords(int flags, Kind kind) {
        List<String> out = new ArrayList<>();
        for (Flag f : table(kind)) {
            if (f.keyword() != null && (flags & f.mask()) != 0) {
                out.add(f.keyword());
            }
        }
        return String.join(" ", out);
    }
}
