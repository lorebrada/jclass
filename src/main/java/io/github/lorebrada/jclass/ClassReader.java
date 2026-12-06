package io.github.lorebrada.jclass;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Parses class files. */
public final class ClassReader {
    private static final int MAGIC = 0xCAFEBABE;

    private ClassReader() {}

    public static ClassFile read(Path path) throws IOException {
        return parse(Files.readAllBytes(path));
    }

    /** Parse a complete class file. Throws {@link ClassFormatException} on malformed input. */
    public static ClassFile parse(byte[] bytes) {
        ByteReader in = new ByteReader(bytes);
        if (in.s4() != MAGIC) {
            throw new ClassFormatException("not a class file: bad magic number");
        }
        int minor = in.u2();
        int major = in.u2();
        ConstantPool cp = ConstantPool.read(in);
        int access = in.u2();
        int thisClass = in.u2();
        int superClass = in.u2();
        cp.className(thisClass);
        if (superClass != 0) {
            cp.className(superClass);
        }
        int[] interfaces = new int[in.u2()];
        for (int i = 0; i < interfaces.length; i++) {
            interfaces[i] = in.u2();
            cp.className(interfaces[i]);
        }
        List<Member> fields = readMembers(in, cp);
        List<Member> methods = readMembers(in, cp);
        List<Attribute> attributes = readAttributes(in, cp);
        if (in.remaining() != 0) {
            throw new ClassFormatException(in.remaining() + " extra bytes after the class file");
        }
        return new ClassFile(minor, major, cp, access, thisClass, superClass, interfaces, fields, methods, attributes);
    }

    private static List<Member> readMembers(ByteReader in, ConstantPool cp) {
        int count = in.u2();
        List<Member> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int access = in.u2();
            int name = in.u2();
            int descriptor = in.u2();
            cp.utf8(name);
            cp.utf8(descriptor);
            out.add(new Member(access, name, descriptor, readAttributes(in, cp)));
        }
        return out;
    }

    private static List<Attribute> readAttributes(ByteReader in, ConstantPool cp) {
        int count = in.u2();
        List<Attribute> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String name = cp.utf8(in.u2());
            int length = in.u4Length();
            byte[] body = in.bytes(length);
            ByteReader b = new ByteReader(body);
            Attribute a = switch (name) {
                case "Code" -> readCode(b, cp);
                case "LineNumberTable" -> {
                    int n = b.u2();
                    List<Attribute.LineNumber> lines = new ArrayList<>(n);
                    for (int k = 0; k < n; k++) {
                        lines.add(new Attribute.LineNumber(b.u2(), b.u2()));
                    }
                    yield new Attribute.LineNumberTable(List.copyOf(lines));
                }
                case "SourceFile" -> new Attribute.SourceFile(checked(cp, b.u2()));
                case "ConstantValue" -> new Attribute.ConstantValue(checked(cp, b.u2()));
                case "Exceptions" -> {
                    int[] idx = new int[b.u2()];
                    for (int k = 0; k < idx.length; k++) {
                        idx[k] = b.u2();
                        cp.className(idx[k]);
                    }
                    yield new Attribute.Exceptions(idx);
                }
                case "BootstrapMethods" -> {
                    int n = b.u2();
                    List<Attribute.BootstrapMethod> methods = new ArrayList<>(n);
                    for (int k = 0; k < n; k++) {
                        int ref = b.u2();
                        cp.get(ref, Constant.MethodHandle.class);
                        int[] args = new int[b.u2()];
                        for (int j = 0; j < args.length; j++) {
                            args[j] = checked(cp, b.u2());
                        }
                        methods.add(new Attribute.BootstrapMethod(ref, args));
                    }
                    yield new Attribute.BootstrapMethods(List.copyOf(methods));
                }
                default -> new Attribute.Raw(name, body);
            };
            if (!(a instanceof Attribute.Raw) && b.remaining() != 0) {
                throw new ClassFormatException("attribute " + name + " is longer than its contents");
            }
            out.add(a);
        }
        return List.copyOf(out);
    }

    private static int checked(ConstantPool cp, int index) {
        cp.get(index);
        return index;
    }

    private static Attribute.Code readCode(ByteReader b, ConstantPool cp) {
        int maxStack = b.u2();
        int maxLocals = b.u2();
        int length = b.u4Length();
        if (length == 0 || length >= 65536) {
            throw new ClassFormatException("code length " + length + " outside 1..65535");
        }
        byte[] code = b.bytes(length);
        int n = b.u2();
        List<Attribute.ExceptionHandler> handlers = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            int start = b.u2();
            int end = b.u2();
            int handler = b.u2();
            int type = b.u2();
            if (type != 0) {
                cp.className(type);
            }
            handlers.add(new Attribute.ExceptionHandler(start, end, handler, type));
        }
        List<Attribute> attributes = readAttributes(b, cp);
        return new Attribute.Code(maxStack, maxLocals, code, List.copyOf(handlers), attributes);
    }
}
