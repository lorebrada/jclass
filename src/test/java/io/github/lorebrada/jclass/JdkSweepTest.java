package io.github.lorebrada.jclass;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Parses and disassembles every class in the running JDK's java.base module and checks what a
 * verifier would check about the shape of the code: instructions are contiguous, every branch and
 * every exception handler lands on an instruction, and every instruction that names a constant
 * names one of a kind it accepts.
 */
class JdkSweepTest {
    private static void check(boolean ok, String where, String what) {
        if (!ok) {
            fail(where + ": " + what);
        }
    }

    private static void checkConstantKind(ConstantPool cp, Instruction insn, String where) {
        int index = insn.constantIndex();
        if (index < 0) {
            return;
        }
        Constant c = cp.get(index);
        boolean ok = switch (insn.opcode()) {
            case GETSTATIC, PUTSTATIC, GETFIELD, PUTFIELD -> c instanceof Constant.FieldRef;
            case INVOKEVIRTUAL -> c instanceof Constant.MethodRef;
            case INVOKESPECIAL, INVOKESTATIC ->
                    c instanceof Constant.MethodRef || c instanceof Constant.InterfaceMethodRef;
            case INVOKEINTERFACE -> c instanceof Constant.InterfaceMethodRef;
            case INVOKEDYNAMIC -> c instanceof Constant.InvokeDynamic;
            case NEW, ANEWARRAY, CHECKCAST, INSTANCEOF, MULTIANEWARRAY -> c instanceof Constant.ClassRef;
            case LDC, LDC_W -> c instanceof Constant.IntegerConst || c instanceof Constant.FloatConst
                    || c instanceof Constant.StringConst || c instanceof Constant.ClassRef
                    || c instanceof Constant.MethodType || c instanceof Constant.MethodHandle
                    || c instanceof Constant.Dynamic;
            case LDC2_W -> c instanceof Constant.LongConst || c instanceof Constant.DoubleConst
                    || c instanceof Constant.Dynamic;
            default -> false;
        };
        check(ok, where, insn.opcode().mnemonic() + " refers to a " + ConstantPool.tagName(c));
    }

    @Test
    void everyClassInJavaBase() throws IOException {
        FileSystem jrt = FileSystems.getFileSystem(URI.create("jrt:/"));
        List<Path> files;
        try (Stream<Path> walk = Files.walk(jrt.getPath("/modules/java.base"))) {
            files = walk.filter(p -> p.toString().endsWith(".class")).toList();
        }
        int methods = 0;
        long instructions = 0;
        for (Path file : files) {
            ClassFile cf = ClassReader.parse(Files.readAllBytes(file));
            ConstantPool cp = cf.constantPool();
            for (Member m : cf.methods()) {
                if (m.code().isEmpty()) {
                    continue;
                }
                String where = cf.name() + "." + m.name(cp) + m.descriptor(cp);
                Attribute.Code code = m.code().get();
                List<Instruction> insns = BytecodeDecoder.decode(code.code());
                Set<Integer> starts = new HashSet<>();
                int expected = 0;
                for (Instruction insn : insns) {
                    check(insn.offset() == expected, where, "gap before offset " + insn.offset());
                    starts.add(insn.offset());
                    expected = insn.next();
                    checkConstantKind(cp, insn, where);
                }
                check(expected == code.code().length, where, "last instruction overruns the code");
                for (Instruction insn : insns) {
                    for (int target : insn.branchTargets()) {
                        check(starts.contains(target), where, "branch at " + insn.offset() + " to " + target);
                    }
                }
                for (Attribute.ExceptionHandler h : code.exceptionTable()) {
                    check(starts.contains(h.startPc()) && starts.contains(h.handlerPc())
                            && (starts.contains(h.endPc()) || h.endPc() == code.code().length)
                            && h.startPc() < h.endPc(), where, "bad exception handler " + h);
                }
                methods++;
                instructions += insns.size();
            }
            String text = Disassembler.disassemble(cf, true);
            assertTrue(text.endsWith("}\n"), cf.name());
        }
        assertTrue(files.size() > 3000, "java.base has " + files.size() + " classes");
        assertTrue(methods > 30000, methods + " methods");
        assertTrue(instructions > 1_000_000, instructions + " instructions");
        System.out.printf("java.base: %d classes, %d methods with code, %d instructions%n",
                files.size(), methods, instructions);
    }
}
