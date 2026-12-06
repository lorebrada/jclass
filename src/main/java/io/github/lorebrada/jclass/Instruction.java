package io.github.lorebrada.jclass;

/**
 * One decoded instruction.
 *
 * <p>{@code operands} depends on the opcode's {@link Opcode.Format}: the immediate value for
 * bipush and sipush, the constant pool index for instructions that take one (plus the argument
 * count for invokeinterface and the dimension count for multianewarray), the local index (and the
 * increment, for iinc), the array type code for newarray, and the <em>absolute</em> target offset
 * for branches. For tableswitch it is {@code [low, high]}, for lookupswitch {@code [npairs]}, and
 * the cases are in {@code switchTable}.
 *
 * @param offset position of the opcode in the method's code array
 * @param wide true if the instruction was prefixed with {@code wide}; {@code opcode} is then the
 *     widened instruction and {@code length} includes the prefix
 */
public record Instruction(
        int offset, Opcode opcode, boolean wide, int length, int[] operands, SwitchTable switchTable) {

    /** Cases of a tableswitch or lookupswitch, with absolute targets. */
    public record SwitchTable(int defaultTarget, int[] keys, int[] targets) {}

    /** Absolute offsets this instruction can jump to, other than the next instruction. */
    public int[] branchTargets() {
        if (switchTable != null) {
            int[] out = new int[switchTable.targets().length + 1];
            out[0] = switchTable.defaultTarget();
            System.arraycopy(switchTable.targets(), 0, out, 1, switchTable.targets().length);
            return out;
        }
        return switch (opcode.format()) {
            case BRANCH, BRANCH_WIDE -> new int[] {operands[0]};
            default -> new int[0];
        };
    }

    /** The constant pool index this instruction refers to, or -1 if it refers to none. */
    public int constantIndex() {
        return switch (opcode.format()) {
            case CONSTANT_U1, CONSTANT_U2, INVOKEINTERFACE, INVOKEDYNAMIC, MULTIANEWARRAY -> operands[0];
            default -> -1;
        };
    }

    /** Offset of the instruction that follows this one. */
    public int next() {
        return offset + length;
    }
}
