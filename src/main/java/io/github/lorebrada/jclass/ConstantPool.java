package io.github.lorebrada.jclass;

import io.github.lorebrada.jclass.Constant.ClassRef;
import io.github.lorebrada.jclass.Constant.DoubleConst;
import io.github.lorebrada.jclass.Constant.Dynamic;
import io.github.lorebrada.jclass.Constant.FieldRef;
import io.github.lorebrada.jclass.Constant.FloatConst;
import io.github.lorebrada.jclass.Constant.IntegerConst;
import io.github.lorebrada.jclass.Constant.InterfaceMethodRef;
import io.github.lorebrada.jclass.Constant.InvokeDynamic;
import io.github.lorebrada.jclass.Constant.LongConst;
import io.github.lorebrada.jclass.Constant.MemberRef;
import io.github.lorebrada.jclass.Constant.MethodHandle;
import io.github.lorebrada.jclass.Constant.MethodRef;
import io.github.lorebrada.jclass.Constant.MethodType;
import io.github.lorebrada.jclass.Constant.ModuleConst;
import io.github.lorebrada.jclass.Constant.NameAndType;
import io.github.lorebrada.jclass.Constant.PackageConst;
import io.github.lorebrada.jclass.Constant.StringConst;
import io.github.lorebrada.jclass.Constant.Unusable;
import io.github.lorebrada.jclass.Constant.Utf8;

/** The constant pool of a class file. Valid indices run from 1 to {@code size() - 1}. */
public final class ConstantPool {
    static final String[] REFERENCE_KINDS = {
        null,
        "REF_getField",
        "REF_getStatic",
        "REF_putField",
        "REF_putStatic",
        "REF_invokeVirtual",
        "REF_invokeStatic",
        "REF_invokeSpecial",
        "REF_newInvokeSpecial",
        "REF_invokeInterface",
    };

    private final Constant[] entries;

    private ConstantPool(Constant[] entries) {
        this.entries = entries;
    }

    static ConstantPool read(ByteReader in) {
        int count = in.u2();
        Constant[] entries = new Constant[count];
        for (int i = 1; i < count; i++) {
            int tag = in.u1();
            Constant c =
                    switch (tag) {
                        case 1 -> new Utf8(in.modifiedUtf8());
                        case 3 -> new IntegerConst(in.s4());
                        case 4 -> new FloatConst(Float.intBitsToFloat(in.s4()));
                        case 5 -> new LongConst(in.s8());
                        case 6 -> new DoubleConst(Double.longBitsToDouble(in.s8()));
                        case 7 -> new ClassRef(in.u2());
                        case 8 -> new StringConst(in.u2());
                        case 9 -> new FieldRef(in.u2(), in.u2());
                        case 10 -> new MethodRef(in.u2(), in.u2());
                        case 11 -> new InterfaceMethodRef(in.u2(), in.u2());
                        case 12 -> new NameAndType(in.u2(), in.u2());
                        case 15 -> new MethodHandle(in.u1(), in.u2());
                        case 16 -> new MethodType(in.u2());
                        case 17 -> new Dynamic(in.u2(), in.u2());
                        case 18 -> new InvokeDynamic(in.u2(), in.u2());
                        case 19 -> new ModuleConst(in.u2());
                        case 20 -> new PackageConst(in.u2());
                        default -> throw new ClassFormatException(
                                "unknown constant pool tag " + tag + " at index " + i);
                    };
            entries[i] = c;
            if (c instanceof LongConst || c instanceof DoubleConst) {
                if (i + 1 >= count) {
                    throw new ClassFormatException("8-byte constant in the last pool slot");
                }
                entries[++i] = new Unusable();
            }
        }
        ConstantPool pool = new ConstantPool(entries);
        pool.validate();
        return pool;
    }

    /** The entry at {@code index}, including the unusable second slot of a long or double. */
    Constant entry(int index) {
        return entries[index];
    }

    private java.util.Map<String, Integer> utf8Indices;

    /**
     * The first index holding the given Utf8 entry, for writing an attribute name: the attribute
     * records keep the name, not where it came from.
     */
    public int utf8Index(String value) {
        if (utf8Indices == null) {
            java.util.Map<String, Integer> m = new java.util.HashMap<>();
            for (int i = entries.length - 1; i >= 1; i--) {
                if (entries[i] instanceof Utf8 u) {
                    m.put(u.value(), i);
                }
            }
            utf8Indices = m;
        }
        Integer i = utf8Indices.get(value);
        if (i == null) {
            throw new IllegalArgumentException("no Utf8 entry \"" + value + "\" in the constant pool");
        }
        return i;
    }

    /** A copy of this pool with the entry at {@code index} replaced, checked like a pool that was read. */
    public ConstantPool with(int index, Constant c) {
        Constant old = get(index);
        boolean wide = c instanceof LongConst || c instanceof DoubleConst;
        if (wide != (old instanceof LongConst || old instanceof DoubleConst) || c instanceof Unusable) {
            throw new IllegalArgumentException("a " + tagName(old) + " can only be replaced by an entry of the same width");
        }
        Constant[] copy = entries.clone();
        copy[index] = c;
        ConstantPool pool = new ConstantPool(copy);
        pool.validate();
        return pool;
    }

    /** One more than the largest valid index, as stored in the class file. */
    public int size() {
        return entries.length;
    }

    /** The entry at {@code index}. */
    public Constant get(int index) {
        if (index < 1 || index >= entries.length) {
            throw new ClassFormatException("constant pool index " + index + " out of range");
        }
        Constant c = entries[index];
        if (c instanceof Unusable) {
            throw new ClassFormatException("constant pool index " + index + " is the second half of an 8-byte constant");
        }
        return c;
    }

    /** The entry at {@code index}, which must be of the given type. */
    public <T extends Constant> T get(int index, Class<T> type) {
        Constant c = get(index);
        if (!type.isInstance(c)) {
            throw new ClassFormatException("constant pool index " + index + " is a "
                    + tagName(c) + ", expected a " + type.getSimpleName());
        }
        return type.cast(c);
    }

    public String utf8(int index) {
        return get(index, Utf8.class).value();
    }

    /** The internal name of the class at {@code index}, such as {@code java/lang/String}. */
    public String className(int index) {
        return utf8(get(index, ClassRef.class).nameIndex());
    }

    public static String tagName(Constant c) {
        return switch (c) {
            case Utf8 u -> "Utf8";
            case IntegerConst k -> "Integer";
            case FloatConst k -> "Float";
            case LongConst k -> "Long";
            case DoubleConst k -> "Double";
            case ClassRef k -> "Class";
            case StringConst k -> "String";
            case FieldRef k -> "Fieldref";
            case MethodRef k -> "Methodref";
            case InterfaceMethodRef k -> "InterfaceMethodref";
            case NameAndType k -> "NameAndType";
            case MethodHandle k -> "MethodHandle";
            case MethodType k -> "MethodType";
            case Dynamic k -> "Dynamic";
            case InvokeDynamic k -> "InvokeDynamic";
            case ModuleConst k -> "Module";
            case PackageConst k -> "Package";
            case Unusable k -> "(unusable)";
        };
    }

    /** Check that every entry's references point at entries of the right kind. */
    private void validate() {
        for (int i = 1; i < entries.length; i++) {
            switch (entries[i]) {
                case ClassRef k -> get(k.nameIndex(), Utf8.class);
                case StringConst k -> get(k.utf8Index(), Utf8.class);
                case MemberRef k -> {
                    get(k.classIndex(), ClassRef.class);
                    get(k.nameAndTypeIndex(), NameAndType.class);
                }
                case NameAndType k -> {
                    get(k.nameIndex(), Utf8.class);
                    get(k.descriptorIndex(), Utf8.class);
                }
                case MethodHandle k -> {
                    if (k.referenceKind() < 1 || k.referenceKind() > 9) {
                        throw new ClassFormatException("bad method handle kind " + k.referenceKind());
                    }
                    get(k.referenceIndex(), MemberRef.class);
                }
                case MethodType k -> get(k.descriptorIndex(), Utf8.class);
                case Dynamic k -> get(k.nameAndTypeIndex(), NameAndType.class);
                case InvokeDynamic k -> get(k.nameAndTypeIndex(), NameAndType.class);
                case ModuleConst k -> get(k.nameIndex(), Utf8.class);
                case PackageConst k -> get(k.nameIndex(), Utf8.class);
                case Utf8 k -> {}
                case IntegerConst k -> {}
                case FloatConst k -> {}
                case LongConst k -> {}
                case DoubleConst k -> {}
                case Unusable k -> {}
            }
        }
    }

    /** {@code name:descriptor}, with special method names quoted as javap does. */
    public String nameAndType(int index) {
        NameAndType nt = get(index, NameAndType.class);
        String name = utf8(nt.nameIndex());
        if (name.startsWith("<")) {
            name = "\"" + name + "\"";
        }
        return name + ":" + utf8(nt.descriptorIndex());
    }

    private String member(MemberRef r) {
        return className(r.classIndex()) + "." + nameAndType(r.nameAndTypeIndex());
    }

    /** A one-line description of the entry, in the style of javap's comments. */
    public String describe(int index) {
        return switch (get(index)) {
            case Utf8 u -> u.value();
            case IntegerConst k -> "int " + k.value();
            case FloatConst k -> "float " + k.value() + "f";
            case LongConst k -> "long " + k.value() + "l";
            case DoubleConst k -> "double " + k.value() + "d";
            case ClassRef k -> "class " + utf8(k.nameIndex());
            case StringConst k -> "String " + escape(utf8(k.utf8Index()));
            case FieldRef k -> "Field " + member(k);
            case MethodRef k -> "Method " + member(k);
            case InterfaceMethodRef k -> "InterfaceMethod " + member(k);
            case NameAndType k -> nameAndType(index);
            case MethodHandle k -> REFERENCE_KINDS[k.referenceKind()] + " "
                    + member(get(k.referenceIndex(), MemberRef.class));
            case MethodType k -> "MethodType " + utf8(k.descriptorIndex());
            case Dynamic k -> "Dynamic #" + k.bootstrapMethodIndex() + ":" + nameAndType(k.nameAndTypeIndex());
            case InvokeDynamic k -> "InvokeDynamic #" + k.bootstrapMethodIndex() + ":"
                    + nameAndType(k.nameAndTypeIndex());
            case ModuleConst k -> "Module " + utf8(k.nameIndex());
            case PackageConst k -> "Package " + utf8(k.nameIndex());
            case Unusable k -> throw new IllegalStateException("unreachable");
        };
    }

    /** The raw fields of the entry, such as {@code #2.#3}, as javap -v prints them. */
    public String operands(int index) {
        return switch (get(index)) {
            case Utf8 u -> escape(u.value());
            case IntegerConst k -> Integer.toString(k.value());
            case FloatConst k -> k.value() + "f";
            case LongConst k -> k.value() + "l";
            case DoubleConst k -> k.value() + "d";
            case ClassRef k -> "#" + k.nameIndex();
            case StringConst k -> "#" + k.utf8Index();
            case MemberRef k -> "#" + k.classIndex() + ".#" + k.nameAndTypeIndex();
            case NameAndType k -> "#" + k.nameIndex() + ":#" + k.descriptorIndex();
            case MethodHandle k -> k.referenceKind() + ":#" + k.referenceIndex();
            case MethodType k -> "#" + k.descriptorIndex();
            case Dynamic k -> "#" + k.bootstrapMethodIndex() + ":#" + k.nameAndTypeIndex();
            case InvokeDynamic k -> "#" + k.bootstrapMethodIndex() + ":#" + k.nameAndTypeIndex();
            case ModuleConst k -> "#" + k.nameIndex();
            case PackageConst k -> "#" + k.nameIndex();
            case Unusable k -> "";
        };
    }

    /** True if {@code index} holds an entry, false for 0 and for the second slot of an 8-byte constant. */
    public boolean isUsable(int index) {
        return index >= 1 && index < entries.length && !(entries[index] instanceof Unusable);
    }

    static String escape(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\n' -> sb.append("\\n");
                case '\t' -> sb.append("\\t");
                case '\r' -> sb.append("\\r");
                case '\\' -> sb.append("\\\\");
                default -> {
                    if (c < 0x20 || c == 0x7F) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
