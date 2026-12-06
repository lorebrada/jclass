package io.github.lorebrada.jclass;

import java.util.ArrayList;
import java.util.List;

/** Renders a class file as text, in a format close to {@code javap -c} (and {@code -v}). */
public final class Disassembler {
    private Disassembler() {}

    public static String disassemble(ClassFile cf, boolean verbose) {
        ConstantPool cp = cf.constantPool();
        StringBuilder sb = new StringBuilder();
        cf.sourceFile().ifPresent(s -> sb.append("Compiled from \"").append(s).append("\"\n"));
        sb.append(classHeader(cf)).append(" {\n");
        if (verbose) {
            sb.append(String.format("  minor version: %d%n", cf.minorVersion()));
            sb.append(String.format("  major version: %d (Java %d)%n", cf.majorVersion(), cf.javaRelease()));
            sb.append(String.format("  flags: (0x%04x) %s%n", cf.accessFlags(),
                    AccessFlags.names(cf.accessFlags(), AccessFlags.Kind.CLASS)));
            sb.append(String.format("  this_class: #%d // %s%n", cf.thisClass(), cf.name()));
            if (cf.superClass() != 0) {
                sb.append(String.format("  super_class: #%d // %s%n", cf.superClass(), cf.superName().orElseThrow()));
            }
            sb.append(String.format("  interfaces: %d, fields: %d, methods: %d, attributes: %d%n",
                    cf.interfaces().length, cf.fields().size(), cf.methods().size(), cf.attributes().size()));
            sb.append("Constant pool:\n");
            for (int i = 1; i < cp.size(); i++) {
                if (!cp.isUsable(i)) {
                    continue;
                }
                Constant c = cp.get(i);
                String comment = c instanceof Constant.Utf8 || c instanceof Constant.IntegerConst
                        || c instanceof Constant.FloatConst || c instanceof Constant.LongConst
                        || c instanceof Constant.DoubleConst
                        ? "" : "// " + cp.describe(i);
                sb.append(String.format("%6s = %-18s %-14s %s", "#" + i, ConstantPool.tagName(c),
                        cp.operands(i), comment).stripTrailing()).append('\n');
            }
        }
        for (Member f : cf.fields()) {
            sb.append(field(cf, f, verbose));
        }
        for (Member m : cf.methods()) {
            sb.append(method(cf, m, verbose));
        }
        sb.append("}\n");
        return sb.toString();
    }

    private static String javaName(String internal) {
        return internal.replace('/', '.');
    }

    private static String classHeader(ClassFile cf) {
        int flags = cf.accessFlags();
        boolean isInterface = (flags & AccessFlags.ACC_INTERFACE) != 0;
        boolean isModule = (flags & 0x8000) != 0;
        List<String> parts = new ArrayList<>();
        String mods = AccessFlags.keywords(isInterface ? flags & ~AccessFlags.ACC_ABSTRACT : flags,
                AccessFlags.Kind.CLASS);
        if (!mods.isEmpty()) {
            parts.add(mods);
        }
        parts.add(isModule ? "module" : isInterface ? "interface" : "class");
        parts.add(javaName(cf.name()));
        String header = String.join(" ", parts);
        List<String> ifaces = cf.interfaceNames().stream().map(Disassembler::javaName).toList();
        if (isInterface) {
            if (!ifaces.isEmpty()) {
                header += " extends " + String.join(", ", ifaces);
            }
        } else {
            String sup = cf.superName().orElse("java/lang/Object");
            if (!sup.equals("java/lang/Object")) {
                header += " extends " + javaName(sup);
            }
            if (!ifaces.isEmpty()) {
                header += " implements " + String.join(", ", ifaces);
            }
        }
        return header;
    }

    private static String join(String mods, String rest) {
        return mods.isEmpty() ? rest : mods + " " + rest;
    }

    private static String field(ClassFile cf, Member f, boolean verbose) {
        ConstantPool cp = cf.constantPool();
        StringBuilder sb = new StringBuilder();
        String mods = AccessFlags.keywords(f.accessFlags(), AccessFlags.Kind.FIELD);
        sb.append("  ").append(join(mods, Descriptors.fieldType(f.descriptor(cp)) + " " + f.name(cp))).append(";\n");
        if (verbose) {
            sb.append("    descriptor: ").append(f.descriptor(cp)).append('\n');
            sb.append(String.format("    flags: (0x%04x) %s%n", f.accessFlags(),
                    AccessFlags.names(f.accessFlags(), AccessFlags.Kind.FIELD)));
            for (Attribute a : f.attributes()) {
                if (a instanceof Attribute.ConstantValue cv) {
                    sb.append("    ConstantValue: ").append(cp.describe(cv.valueIndex())).append('\n');
                }
            }
        }
        sb.append('\n');
        return sb.toString();
    }

    static String methodHeader(ClassFile cf, Member m) {
        ConstantPool cp = cf.constantPool();
        String name = m.name(cp);
        if (name.equals("<clinit>")) {
            return "static {}";
        }
        Descriptors.MethodType type = Descriptors.methodType(m.descriptor(cp));
        List<String> params = new ArrayList<>(type.parameters());
        if ((m.accessFlags() & 0x0080) != 0 && !params.isEmpty()) {
            String last = params.get(params.size() - 1);
            if (last.endsWith("[]")) {
                params.set(params.size() - 1, last.substring(0, last.length() - 2) + "...");
            }
        }
        String mods = AccessFlags.keywords(m.accessFlags(), AccessFlags.Kind.METHOD);
        String args = "(" + String.join(", ", params) + ")";
        if (name.equals("<init>")) {
            return join(mods, javaName(cf.name()) + args);
        }
        return join(mods, type.returnType() + " " + name + args);
    }

    private static String method(ClassFile cf, Member m, boolean verbose) {
        ConstantPool cp = cf.constantPool();
        StringBuilder sb = new StringBuilder();
        sb.append("  ").append(methodHeader(cf, m)).append(";\n");
        if (verbose) {
            sb.append("    descriptor: ").append(m.descriptor(cp)).append('\n');
            sb.append(String.format("    flags: (0x%04x) %s%n", m.accessFlags(),
                    AccessFlags.names(m.accessFlags(), AccessFlags.Kind.METHOD)));
        }
        m.code().ifPresent(code -> {
            sb.append("    Code:\n");
            if (verbose) {
                sb.append(String.format("      stack=%d, locals=%d%n", code.maxStack(), code.maxLocals()));
            }
            for (Instruction insn : BytecodeDecoder.decode(code.code())) {
                sb.append(String.format("%8d: %s%n", insn.offset(), render(cp, insn)));
            }
            if (!code.exceptionTable().isEmpty()) {
                sb.append("    Exception table:\n       from    to  target type\n");
                for (Attribute.ExceptionHandler h : code.exceptionTable()) {
                    String type = h.catchType() == 0 ? "any" : "Class " + cp.className(h.catchType());
                    sb.append(String.format("%11d%6d%8d   %s%n", h.startPc(), h.endPc(), h.handlerPc(), type));
                }
            }
            if (verbose) {
                for (Attribute a : code.attributes()) {
                    if (a instanceof Attribute.LineNumberTable t) {
                        sb.append("    LineNumberTable:\n");
                        for (Attribute.LineNumber ln : t.lines()) {
                            sb.append(String.format("      line %d: %d%n", ln.line(), ln.startPc()));
                        }
                    }
                }
            }
        });
        if (verbose) {
            for (Attribute a : m.attributes()) {
                if (a instanceof Attribute.Exceptions ex) {
                    List<String> names = new ArrayList<>();
                    for (int idx : ex.exceptionIndices()) {
                        names.add(javaName(cp.className(idx)));
                    }
                    sb.append("    Exceptions:\n      throws ").append(String.join(", ", names)).append('\n');
                }
            }
        }
        sb.append('\n');
        return sb.toString();
    }

    /** One instruction, without its offset: mnemonic, operands and a comment for constants. */
    public static String render(ConstantPool cp, Instruction insn) {
        String mn = insn.wide() ? insn.opcode().mnemonic() + "_w" : insn.opcode().mnemonic();
        int[] ops = insn.operands();
        String args = switch (insn.opcode().format()) {
            case NONE -> "";
            case BYTE, SHORT, LOCAL, BRANCH, BRANCH_WIDE -> Integer.toString(ops[0]);
            case IINC -> ops[0] + ", " + ops[1];
            case CONSTANT_U1, CONSTANT_U2 -> String.format("#%-18d // %s", ops[0], cp.describe(ops[0]));
            case INVOKEINTERFACE -> String.format("%-19s // %s", "#" + ops[0] + ",  " + ops[1], cp.describe(ops[0]));
            case INVOKEDYNAMIC -> String.format("%-19s // %s", "#" + ops[0] + ",  0", cp.describe(ops[0]));
            case MULTIANEWARRAY -> String.format("%-19s // %s", "#" + ops[0] + ",  " + ops[1], cp.describe(ops[0]));
            case NEWARRAY -> BytecodeDecoder.arrayTypeName(ops[0]);
            case TABLESWITCH, LOOKUPSWITCH -> switchBody(insn);
            case WIDE -> throw new IllegalStateException("wide is decoded into the instruction it modifies");
        };
        return args.isEmpty() ? mn : String.format("%-13s %s", mn, args).stripTrailing();
    }

    private static String switchBody(Instruction insn) {
        Instruction.SwitchTable t = insn.switchTable();
        StringBuilder sb = new StringBuilder();
        if (insn.opcode() == Opcode.TABLESWITCH) {
            sb.append("{ // ").append(insn.operands()[0]).append(" to ").append(insn.operands()[1]).append('\n');
        } else {
            sb.append("{ // ").append(t.keys().length).append('\n');
        }
        for (int i = 0; i < t.keys().length; i++) {
            sb.append(String.format("%22d: %d%n", t.keys()[i], t.targets()[i]));
        }
        sb.append(String.format("%22s: %d%n", "default", t.defaultTarget()));
        sb.append("          }");
        return sb.toString();
    }
}
