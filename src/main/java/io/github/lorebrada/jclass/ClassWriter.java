package io.github.lorebrada.jclass;

import java.util.List;

/**
 * Writes a {@link ClassFile} back to the class file format. Writing what {@link ClassReader} read
 * gives back the same bytes: the constant pool keeps its order, unknown attributes keep their raw
 * bytes, and the parsed ones are encoded as the JVM specification lays them out.
 */
public final class ClassWriter {
    private ClassWriter() {}

    public static byte[] write(ClassFile cf) {
        ByteWriter out = new ByteWriter();
        ConstantPool cp = cf.constantPool();
        out.s4(0xCAFEBABE);
        out.u2(cf.minorVersion());
        out.u2(cf.majorVersion());
        writePool(out, cp);
        out.u2(cf.accessFlags());
        out.u2(cf.thisClass());
        out.u2(cf.superClass());
        out.u2(cf.interfaces().length);
        for (int i : cf.interfaces()) {
            out.u2(i);
        }
        writeMembers(out, cp, cf.fields());
        writeMembers(out, cp, cf.methods());
        writeAttributes(out, cp, cf.attributes());
        return out.toByteArray();
    }

    private static void writePool(ByteWriter out, ConstantPool cp) {
        out.u2(cp.size());
        for (int i = 1; i < cp.size(); i++) {
            Constant c = cp.entry(i);
            if (c instanceof Constant.Unusable) {
                continue; // the second slot of a long or double takes no bytes
            }
            out.u1(c.tag());
            switch (c) {
                case Constant.Utf8 k -> out.modifiedUtf8(k.value());
                case Constant.IntegerConst k -> out.s4(k.value());
                case Constant.FloatConst k -> out.s4(Float.floatToRawIntBits(k.value()));
                case Constant.LongConst k -> out.s8(k.value());
                case Constant.DoubleConst k -> out.s8(Double.doubleToRawLongBits(k.value()));
                case Constant.ClassRef k -> out.u2(k.nameIndex());
                case Constant.StringConst k -> out.u2(k.utf8Index());
                case Constant.MemberRef k -> {
                    out.u2(k.classIndex());
                    out.u2(k.nameAndTypeIndex());
                }
                case Constant.NameAndType k -> {
                    out.u2(k.nameIndex());
                    out.u2(k.descriptorIndex());
                }
                case Constant.MethodHandle k -> {
                    out.u1(k.referenceKind());
                    out.u2(k.referenceIndex());
                }
                case Constant.MethodType k -> out.u2(k.descriptorIndex());
                case Constant.Dynamic k -> {
                    out.u2(k.bootstrapMethodIndex());
                    out.u2(k.nameAndTypeIndex());
                }
                case Constant.InvokeDynamic k -> {
                    out.u2(k.bootstrapMethodIndex());
                    out.u2(k.nameAndTypeIndex());
                }
                case Constant.ModuleConst k -> out.u2(k.nameIndex());
                case Constant.PackageConst k -> out.u2(k.nameIndex());
                case Constant.Unusable k -> throw new AssertionError("skipped above");
            }
        }
    }

    private static void writeMembers(ByteWriter out, ConstantPool cp, List<Member> members) {
        out.u2(members.size());
        for (Member m : members) {
            out.u2(m.accessFlags());
            out.u2(m.nameIndex());
            out.u2(m.descriptorIndex());
            writeAttributes(out, cp, m.attributes());
        }
    }

    private static void writeAttributes(ByteWriter out, ConstantPool cp, List<Attribute> attributes) {
        out.u2(attributes.size());
        for (Attribute a : attributes) {
            ByteWriter body = new ByteWriter();
            switch (a) {
                case Attribute.Raw r -> body.bytes(r.data());
                case Attribute.Code c -> {
                    body.u2(c.maxStack());
                    body.u2(c.maxLocals());
                    body.s4(c.code().length);
                    body.bytes(c.code());
                    body.u2(c.exceptionTable().size());
                    for (Attribute.ExceptionHandler h : c.exceptionTable()) {
                        body.u2(h.startPc());
                        body.u2(h.endPc());
                        body.u2(h.handlerPc());
                        body.u2(h.catchType());
                    }
                    writeAttributes(body, cp, c.attributes());
                }
                case Attribute.LineNumberTable t -> {
                    body.u2(t.lines().size());
                    for (Attribute.LineNumber n : t.lines()) {
                        body.u2(n.startPc());
                        body.u2(n.line());
                    }
                }
                case Attribute.SourceFile s -> body.u2(s.sourceFileIndex());
                case Attribute.ConstantValue v -> body.u2(v.valueIndex());
                case Attribute.Exceptions e -> {
                    body.u2(e.exceptionIndices().length);
                    for (int i : e.exceptionIndices()) {
                        body.u2(i);
                    }
                }
                case Attribute.BootstrapMethods b -> {
                    body.u2(b.methods().size());
                    for (Attribute.BootstrapMethod m : b.methods()) {
                        body.u2(m.methodRefIndex());
                        body.u2(m.argumentIndices().length);
                        for (int i : m.argumentIndices()) {
                            body.u2(i);
                        }
                    }
                }
            }
            out.u2(cp.utf8Index(a.name()));
            out.s4(body.size());
            out.bytes(body.toByteArray());
        }
    }
}
