package io.github.lorebrada.jclass;

import java.util.List;

/**
 * An attribute (JVMS 4.7). The attributes needed to disassemble code are parsed; the rest are kept
 * as raw bytes, which is what a JVM does with attributes it does not recognize.
 */
public sealed interface Attribute {
    String name();

    record Raw(String name, byte[] data) implements Attribute {}

    record ExceptionHandler(int startPc, int endPc, int handlerPc, int catchType) {}

    record Code(
            int maxStack, int maxLocals, byte[] code, List<ExceptionHandler> exceptionTable, List<Attribute> attributes)
            implements Attribute {
        public String name() {
            return "Code";
        }
    }

    record LineNumber(int startPc, int line) {}

    record LineNumberTable(List<LineNumber> lines) implements Attribute {
        public String name() {
            return "LineNumberTable";
        }
    }

    record SourceFile(int sourceFileIndex) implements Attribute {
        public String name() {
            return "SourceFile";
        }
    }

    record ConstantValue(int valueIndex) implements Attribute {
        public String name() {
            return "ConstantValue";
        }
    }

    record Exceptions(int[] exceptionIndices) implements Attribute {
        public String name() {
            return "Exceptions";
        }
    }

    record BootstrapMethod(int methodRefIndex, int[] argumentIndices) {}

    record BootstrapMethods(List<BootstrapMethod> methods) implements Attribute {
        public String name() {
            return "BootstrapMethods";
        }
    }
}
