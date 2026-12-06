package io.github.lorebrada.jclass;

import java.util.ArrayList;
import java.util.List;

/** Decodes a method's code array into instructions (JVMS 4.7.3 and chapter 6). */
public final class BytecodeDecoder {
    private BytecodeDecoder() {}

    /** The array type codes accepted by newarray (JVMS 6.5.newarray). */
    public static String arrayTypeName(int atype) {
        return switch (atype) {
            case 4 -> "boolean";
            case 5 -> "char";
            case 6 -> "float";
            case 7 -> "double";
            case 8 -> "byte";
            case 9 -> "short";
            case 10 -> "int";
            case 11 -> "long";
            default -> throw new ClassFormatException("invalid newarray type " + atype);
        };
    }

    /**
     * Decode every instruction in {@code code}. The instructions are contiguous: each one starts
     * where the previous one ends and the last one ends at {@code code.length}.
     */
    public static List<Instruction> decode(byte[] code) {
        List<Instruction> out = new ArrayList<>();
        ByteReader in = new ByteReader(code);
        while (in.remaining() > 0) {
            int offset = in.position();
            int b = in.u1();
            Opcode op = Opcode.of(b);
            if (op == null) {
                throw new ClassFormatException(String.format("invalid opcode 0x%02x at offset %d", b, offset));
            }
            boolean wide = false;
            if (op == Opcode.WIDE) {
                int b2 = in.u1();
                op = Opcode.of(b2);
                if (op == null || (op.format() != Opcode.Format.LOCAL && op.format() != Opcode.Format.IINC)) {
                    throw new ClassFormatException(
                            String.format("wide cannot modify opcode 0x%02x at offset %d", b2, offset));
                }
                wide = true;
            }
            int[] operands;
            Instruction.SwitchTable table = null;
            switch (op.format()) {
                case NONE -> operands = new int[0];
                case BYTE -> operands = new int[] {in.s1()};
                case SHORT -> operands = new int[] {in.s2()};
                case CONSTANT_U1 -> operands = new int[] {in.u1()};
                case CONSTANT_U2 -> operands = new int[] {in.u2()};
                case LOCAL -> operands = new int[] {wide ? in.u2() : in.u1()};
                case IINC -> operands = wide ? new int[] {in.u2(), in.s2()} : new int[] {in.u1(), in.s1()};
                case BRANCH -> operands = new int[] {offset + in.s2()};
                case BRANCH_WIDE -> operands = new int[] {offset + in.s4()};
                case INVOKEINTERFACE -> {
                    int index = in.u2();
                    int count = in.u1();
                    if (count == 0 || in.u1() != 0) {
                        throw new ClassFormatException("malformed invokeinterface at offset " + offset);
                    }
                    operands = new int[] {index, count};
                }
                case INVOKEDYNAMIC -> {
                    int index = in.u2();
                    if (in.u1() != 0 || in.u1() != 0) {
                        throw new ClassFormatException("malformed invokedynamic at offset " + offset);
                    }
                    operands = new int[] {index};
                }
                case NEWARRAY -> {
                    int atype = in.u1();
                    arrayTypeName(atype);
                    operands = new int[] {atype};
                }
                case MULTIANEWARRAY -> {
                    int index = in.u2();
                    int dims = in.u1();
                    if (dims == 0) {
                        throw new ClassFormatException("multianewarray with 0 dimensions at offset " + offset);
                    }
                    operands = new int[] {index, dims};
                }
                case TABLESWITCH -> {
                    skipPadding(in);
                    int def = offset + in.s4();
                    int low = in.s4();
                    int high = in.s4();
                    long n = (long) high - low + 1;
                    if (n <= 0 || n * 4 > in.remaining()) {
                        throw new ClassFormatException("malformed tableswitch at offset " + offset);
                    }
                    int[] keys = new int[(int) n];
                    int[] targets = new int[(int) n];
                    for (int i = 0; i < n; i++) {
                        keys[i] = low + i;
                        targets[i] = offset + in.s4();
                    }
                    operands = new int[] {low, high};
                    table = new Instruction.SwitchTable(def, keys, targets);
                }
                case LOOKUPSWITCH -> {
                    skipPadding(in);
                    int def = offset + in.s4();
                    int npairs = in.s4();
                    if (npairs < 0 || (long) npairs * 8 > in.remaining()) {
                        throw new ClassFormatException("malformed lookupswitch at offset " + offset);
                    }
                    int[] keys = new int[npairs];
                    int[] targets = new int[npairs];
                    for (int i = 0; i < npairs; i++) {
                        keys[i] = in.s4();
                        targets[i] = offset + in.s4();
                        if (i > 0 && keys[i] <= keys[i - 1]) {
                            throw new ClassFormatException("lookupswitch keys not sorted at offset " + offset);
                        }
                    }
                    operands = new int[] {npairs};
                    table = new Instruction.SwitchTable(def, keys, targets);
                }
                case WIDE -> throw new ClassFormatException("wide modifying wide at offset " + offset);
                default -> throw new IllegalStateException("unhandled format " + op.format());
            }
            out.add(new Instruction(offset, op, wide, in.position() - offset, operands, table));
        }
        return out;
    }

    /** tableswitch and lookupswitch align their operands to a multiple of 4 from the start of the code. */
    private static void skipPadding(ByteReader in) {
        while (in.position() % 4 != 0) {
            in.u1();
        }
    }
}
