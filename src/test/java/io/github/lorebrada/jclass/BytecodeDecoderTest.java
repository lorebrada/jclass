package io.github.lorebrada.jclass;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class BytecodeDecoderTest {
    private static byte[] bytes(int... values) {
        byte[] b = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            b[i] = (byte) values[i];
        }
        return b;
    }

    private static List<String> mnemonics(List<Instruction> insns) {
        return insns.stream().map(i -> i.opcode().mnemonic()).toList();
    }

    @Test
    void decodesStraightLineCode() {
        // iload_0, iload_1, iadd, ireturn
        List<Instruction> insns = BytecodeDecoder.decode(bytes(0x1a, 0x1b, 0x60, 0xac));
        assertEquals(List.of("iload_0", "iload_1", "iadd", "ireturn"), mnemonics(insns));
        assertEquals(3, insns.get(3).offset());
    }

    @Test
    void immediatesAreSigned() {
        // bipush -2, sipush -300
        List<Instruction> insns = BytecodeDecoder.decode(bytes(0x10, 0xfe, 0x11, 0xfe, 0xd4));
        assertEquals(-2, insns.get(0).operands()[0]);
        assertEquals(-300, insns.get(1).operands()[0]);
    }

    @Test
    void branchTargetsAreAbsolute() {
        // 0: nop  1: nop  2: goto -2 (to 0)  5: goto_w +6 (to 11) ... padded with nops
        byte[] code = bytes(0x00, 0x00, 0xa7, 0xff, 0xfe, 0xc8, 0x00, 0x00, 0x00, 0x06, 0x00, 0xb1);
        List<Instruction> insns = BytecodeDecoder.decode(code);
        assertArrayEquals(new int[] {0}, insns.get(2).branchTargets());
        assertArrayEquals(new int[] {11}, insns.get(3).branchTargets());
        assertEquals(5, insns.get(3).length());
    }

    @Test
    void tableswitchIsPaddedFromTheStartOfTheCode() {
        // 0: iload_0
        // 1: tableswitch, 2 padding bytes, default=+27, low=1, high=2, offsets +23, +25
        // 24: iconst_1, ireturn   26: iconst_2, ireturn   28: iconst_0, ireturn
        byte[] code = bytes(
                0x1a, 0xaa, 0, 0,
                0, 0, 0, 27,
                0, 0, 0, 1,
                0, 0, 0, 2,
                0, 0, 0, 23,
                0, 0, 0, 25,
                0x04, 0xac, 0x05, 0xac, 0x03, 0xac);
        List<Instruction> insns = BytecodeDecoder.decode(code);
        Instruction sw = insns.get(1);
        assertEquals(Opcode.TABLESWITCH, sw.opcode());
        assertEquals(23, sw.length());
        assertArrayEquals(new int[] {1, 2}, sw.switchTable().keys());
        assertArrayEquals(new int[] {24, 26}, sw.switchTable().targets());
        assertEquals(28, sw.switchTable().defaultTarget());
        assertEquals(24, insns.get(2).offset());
    }

    @Test
    void lookupswitchKeysMustBeSorted() {
        byte[] code = bytes(
                0x1a, 0xab, 0, 0,
                0, 0, 0, 20,
                0, 0, 0, 2,
                0, 0, 0, 5, 0, 0, 0, 20,
                0, 0, 0, 3, 0, 0, 0, 20,
                0xb1);
        assertThrows(ClassFormatException.class, () -> BytecodeDecoder.decode(code));
    }

    @Test
    void wideWidensIndexAndIncrement() {
        // wide iinc 300, -10; wide iload 256; return
        byte[] code = bytes(0xc4, 0x84, 0x01, 0x2c, 0xff, 0xf6, 0xc4, 0x15, 0x01, 0x00, 0xb1);
        List<Instruction> insns = BytecodeDecoder.decode(code);
        Instruction iinc = insns.get(0);
        assertEquals(Opcode.IINC, iinc.opcode());
        assertTrue(iinc.wide());
        assertEquals(6, iinc.length());
        assertArrayEquals(new int[] {300, -10}, iinc.operands());
        assertEquals(256, insns.get(1).operands()[0]);
        assertEquals(6, insns.get(1).offset());
    }

    @Test
    void wideCannotModifyOtherInstructions() {
        assertThrows(ClassFormatException.class, () -> BytecodeDecoder.decode(bytes(0xc4, 0x00)));
    }

    @Test
    void rejectsReservedOpcodesAndTruncation() {
        assertThrows(ClassFormatException.class, () -> BytecodeDecoder.decode(bytes(0xca)));
        assertThrows(ClassFormatException.class, () -> BytecodeDecoder.decode(bytes(0xff)));
        assertThrows(ClassFormatException.class, () -> BytecodeDecoder.decode(bytes(0x11, 0x01)));
    }

    @Test
    void invokeinterfaceAndInvokedynamicCheckTheirZeroBytes() {
        List<Instruction> ok = BytecodeDecoder.decode(bytes(0xb9, 0x00, 0x07, 0x02, 0x00));
        assertArrayEquals(new int[] {7, 2}, ok.get(0).operands());
        assertEquals(7, ok.get(0).constantIndex());
        assertThrows(ClassFormatException.class, () -> BytecodeDecoder.decode(bytes(0xba, 0x00, 0x07, 0x00, 0x01)));
    }

    @Test
    void everyOpcodeHasAUniqueCodeAndMnemonic() {
        assertEquals(202, Opcode.values().length);
        for (int code = 0; code < 202; code++) {
            assertEquals(code, Opcode.of(code).code());
        }
        assertEquals(202, java.util.Arrays.stream(Opcode.values()).map(Opcode::mnemonic).distinct().count());
        assertEquals(null, Opcode.of(0xca));
    }
}
