package io.github.lorebrada.jclass;

/** One constant pool entry (JVMS 4.4). Indices refer to other entries in the same pool. */
public sealed interface Constant {
    /** The tag byte that introduces this entry in the class file. */
    int tag();

    record Utf8(String value) implements Constant {
        public int tag() {
            return 1;
        }
    }

    record IntegerConst(int value) implements Constant {
        public int tag() {
            return 3;
        }
    }

    record FloatConst(float value) implements Constant {
        public int tag() {
            return 4;
        }
    }

    record LongConst(long value) implements Constant {
        public int tag() {
            return 5;
        }
    }

    record DoubleConst(double value) implements Constant {
        public int tag() {
            return 6;
        }
    }

    record ClassRef(int nameIndex) implements Constant {
        public int tag() {
            return 7;
        }
    }

    record StringConst(int utf8Index) implements Constant {
        public int tag() {
            return 8;
        }
    }

    /** Fieldref, Methodref and InterfaceMethodref share a layout. */
    sealed interface MemberRef extends Constant permits FieldRef, MethodRef, InterfaceMethodRef {
        int classIndex();

        int nameAndTypeIndex();
    }

    record FieldRef(int classIndex, int nameAndTypeIndex) implements MemberRef {
        public int tag() {
            return 9;
        }
    }

    record MethodRef(int classIndex, int nameAndTypeIndex) implements MemberRef {
        public int tag() {
            return 10;
        }
    }

    record InterfaceMethodRef(int classIndex, int nameAndTypeIndex) implements MemberRef {
        public int tag() {
            return 11;
        }
    }

    record NameAndType(int nameIndex, int descriptorIndex) implements Constant {
        public int tag() {
            return 12;
        }
    }

    record MethodHandle(int referenceKind, int referenceIndex) implements Constant {
        public int tag() {
            return 15;
        }
    }

    record MethodType(int descriptorIndex) implements Constant {
        public int tag() {
            return 16;
        }
    }

    /** A dynamically computed constant, resolved by a bootstrap method (Java 11). */
    record Dynamic(int bootstrapMethodIndex, int nameAndTypeIndex) implements Constant {
        public int tag() {
            return 17;
        }
    }

    record InvokeDynamic(int bootstrapMethodIndex, int nameAndTypeIndex) implements Constant {
        public int tag() {
            return 18;
        }
    }

    record ModuleConst(int nameIndex) implements Constant {
        public int tag() {
            return 19;
        }
    }

    record PackageConst(int nameIndex) implements Constant {
        public int tag() {
            return 20;
        }
    }

    /** The slot after a Long or Double, which the format leaves unusable. */
    record Unusable() implements Constant {
        public int tag() {
            return 0;
        }
    }
}
