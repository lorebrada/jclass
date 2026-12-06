package io.github.lorebrada.jclass;

/**
 * The 202 opcodes defined by the JVM specification (JVMS chapter 6), 0x00 to 0xC9. The reserved
 * opcodes breakpoint (0xCA), impdep1 (0xFE) and impdep2 (0xFF) may not appear in a class file and
 * are rejected by the decoder.
 */
public enum Opcode {
    NOP(0, "nop", Format.NONE),
    ACONST_NULL(1, "aconst_null", Format.NONE),
    ICONST_M1(2, "iconst_m1", Format.NONE),
    ICONST_0(3, "iconst_0", Format.NONE),
    ICONST_1(4, "iconst_1", Format.NONE),
    ICONST_2(5, "iconst_2", Format.NONE),
    ICONST_3(6, "iconst_3", Format.NONE),
    ICONST_4(7, "iconst_4", Format.NONE),
    ICONST_5(8, "iconst_5", Format.NONE),
    LCONST_0(9, "lconst_0", Format.NONE),
    LCONST_1(10, "lconst_1", Format.NONE),
    FCONST_0(11, "fconst_0", Format.NONE),
    FCONST_1(12, "fconst_1", Format.NONE),
    FCONST_2(13, "fconst_2", Format.NONE),
    DCONST_0(14, "dconst_0", Format.NONE),
    DCONST_1(15, "dconst_1", Format.NONE),
    BIPUSH(16, "bipush", Format.BYTE),
    SIPUSH(17, "sipush", Format.SHORT),
    LDC(18, "ldc", Format.CONSTANT_U1),
    LDC_W(19, "ldc_w", Format.CONSTANT_U2),
    LDC2_W(20, "ldc2_w", Format.CONSTANT_U2),
    ILOAD(21, "iload", Format.LOCAL),
    LLOAD(22, "lload", Format.LOCAL),
    FLOAD(23, "fload", Format.LOCAL),
    DLOAD(24, "dload", Format.LOCAL),
    ALOAD(25, "aload", Format.LOCAL),
    ILOAD_0(26, "iload_0", Format.NONE),
    ILOAD_1(27, "iload_1", Format.NONE),
    ILOAD_2(28, "iload_2", Format.NONE),
    ILOAD_3(29, "iload_3", Format.NONE),
    LLOAD_0(30, "lload_0", Format.NONE),
    LLOAD_1(31, "lload_1", Format.NONE),
    LLOAD_2(32, "lload_2", Format.NONE),
    LLOAD_3(33, "lload_3", Format.NONE),
    FLOAD_0(34, "fload_0", Format.NONE),
    FLOAD_1(35, "fload_1", Format.NONE),
    FLOAD_2(36, "fload_2", Format.NONE),
    FLOAD_3(37, "fload_3", Format.NONE),
    DLOAD_0(38, "dload_0", Format.NONE),
    DLOAD_1(39, "dload_1", Format.NONE),
    DLOAD_2(40, "dload_2", Format.NONE),
    DLOAD_3(41, "dload_3", Format.NONE),
    ALOAD_0(42, "aload_0", Format.NONE),
    ALOAD_1(43, "aload_1", Format.NONE),
    ALOAD_2(44, "aload_2", Format.NONE),
    ALOAD_3(45, "aload_3", Format.NONE),
    IALOAD(46, "iaload", Format.NONE),
    LALOAD(47, "laload", Format.NONE),
    FALOAD(48, "faload", Format.NONE),
    DALOAD(49, "daload", Format.NONE),
    AALOAD(50, "aaload", Format.NONE),
    BALOAD(51, "baload", Format.NONE),
    CALOAD(52, "caload", Format.NONE),
    SALOAD(53, "saload", Format.NONE),
    ISTORE(54, "istore", Format.LOCAL),
    LSTORE(55, "lstore", Format.LOCAL),
    FSTORE(56, "fstore", Format.LOCAL),
    DSTORE(57, "dstore", Format.LOCAL),
    ASTORE(58, "astore", Format.LOCAL),
    ISTORE_0(59, "istore_0", Format.NONE),
    ISTORE_1(60, "istore_1", Format.NONE),
    ISTORE_2(61, "istore_2", Format.NONE),
    ISTORE_3(62, "istore_3", Format.NONE),
    LSTORE_0(63, "lstore_0", Format.NONE),
    LSTORE_1(64, "lstore_1", Format.NONE),
    LSTORE_2(65, "lstore_2", Format.NONE),
    LSTORE_3(66, "lstore_3", Format.NONE),
    FSTORE_0(67, "fstore_0", Format.NONE),
    FSTORE_1(68, "fstore_1", Format.NONE),
    FSTORE_2(69, "fstore_2", Format.NONE),
    FSTORE_3(70, "fstore_3", Format.NONE),
    DSTORE_0(71, "dstore_0", Format.NONE),
    DSTORE_1(72, "dstore_1", Format.NONE),
    DSTORE_2(73, "dstore_2", Format.NONE),
    DSTORE_3(74, "dstore_3", Format.NONE),
    ASTORE_0(75, "astore_0", Format.NONE),
    ASTORE_1(76, "astore_1", Format.NONE),
    ASTORE_2(77, "astore_2", Format.NONE),
    ASTORE_3(78, "astore_3", Format.NONE),
    IASTORE(79, "iastore", Format.NONE),
    LASTORE(80, "lastore", Format.NONE),
    FASTORE(81, "fastore", Format.NONE),
    DASTORE(82, "dastore", Format.NONE),
    AASTORE(83, "aastore", Format.NONE),
    BASTORE(84, "bastore", Format.NONE),
    CASTORE(85, "castore", Format.NONE),
    SASTORE(86, "sastore", Format.NONE),
    POP(87, "pop", Format.NONE),
    POP2(88, "pop2", Format.NONE),
    DUP(89, "dup", Format.NONE),
    DUP_X1(90, "dup_x1", Format.NONE),
    DUP_X2(91, "dup_x2", Format.NONE),
    DUP2(92, "dup2", Format.NONE),
    DUP2_X1(93, "dup2_x1", Format.NONE),
    DUP2_X2(94, "dup2_x2", Format.NONE),
    SWAP(95, "swap", Format.NONE),
    IADD(96, "iadd", Format.NONE),
    LADD(97, "ladd", Format.NONE),
    FADD(98, "fadd", Format.NONE),
    DADD(99, "dadd", Format.NONE),
    ISUB(100, "isub", Format.NONE),
    LSUB(101, "lsub", Format.NONE),
    FSUB(102, "fsub", Format.NONE),
    DSUB(103, "dsub", Format.NONE),
    IMUL(104, "imul", Format.NONE),
    LMUL(105, "lmul", Format.NONE),
    FMUL(106, "fmul", Format.NONE),
    DMUL(107, "dmul", Format.NONE),
    IDIV(108, "idiv", Format.NONE),
    LDIV(109, "ldiv", Format.NONE),
    FDIV(110, "fdiv", Format.NONE),
    DDIV(111, "ddiv", Format.NONE),
    IREM(112, "irem", Format.NONE),
    LREM(113, "lrem", Format.NONE),
    FREM(114, "frem", Format.NONE),
    DREM(115, "drem", Format.NONE),
    INEG(116, "ineg", Format.NONE),
    LNEG(117, "lneg", Format.NONE),
    FNEG(118, "fneg", Format.NONE),
    DNEG(119, "dneg", Format.NONE),
    ISHL(120, "ishl", Format.NONE),
    LSHL(121, "lshl", Format.NONE),
    ISHR(122, "ishr", Format.NONE),
    LSHR(123, "lshr", Format.NONE),
    IUSHR(124, "iushr", Format.NONE),
    LUSHR(125, "lushr", Format.NONE),
    IAND(126, "iand", Format.NONE),
    LAND(127, "land", Format.NONE),
    IOR(128, "ior", Format.NONE),
    LOR(129, "lor", Format.NONE),
    IXOR(130, "ixor", Format.NONE),
    LXOR(131, "lxor", Format.NONE),
    IINC(132, "iinc", Format.IINC),
    I2L(133, "i2l", Format.NONE),
    I2F(134, "i2f", Format.NONE),
    I2D(135, "i2d", Format.NONE),
    L2I(136, "l2i", Format.NONE),
    L2F(137, "l2f", Format.NONE),
    L2D(138, "l2d", Format.NONE),
    F2I(139, "f2i", Format.NONE),
    F2L(140, "f2l", Format.NONE),
    F2D(141, "f2d", Format.NONE),
    D2I(142, "d2i", Format.NONE),
    D2L(143, "d2l", Format.NONE),
    D2F(144, "d2f", Format.NONE),
    I2B(145, "i2b", Format.NONE),
    I2C(146, "i2c", Format.NONE),
    I2S(147, "i2s", Format.NONE),
    LCMP(148, "lcmp", Format.NONE),
    FCMPL(149, "fcmpl", Format.NONE),
    FCMPG(150, "fcmpg", Format.NONE),
    DCMPL(151, "dcmpl", Format.NONE),
    DCMPG(152, "dcmpg", Format.NONE),
    IFEQ(153, "ifeq", Format.BRANCH),
    IFNE(154, "ifne", Format.BRANCH),
    IFLT(155, "iflt", Format.BRANCH),
    IFGE(156, "ifge", Format.BRANCH),
    IFGT(157, "ifgt", Format.BRANCH),
    IFLE(158, "ifle", Format.BRANCH),
    IF_ICMPEQ(159, "if_icmpeq", Format.BRANCH),
    IF_ICMPNE(160, "if_icmpne", Format.BRANCH),
    IF_ICMPLT(161, "if_icmplt", Format.BRANCH),
    IF_ICMPGE(162, "if_icmpge", Format.BRANCH),
    IF_ICMPGT(163, "if_icmpgt", Format.BRANCH),
    IF_ICMPLE(164, "if_icmple", Format.BRANCH),
    IF_ACMPEQ(165, "if_acmpeq", Format.BRANCH),
    IF_ACMPNE(166, "if_acmpne", Format.BRANCH),
    GOTO(167, "goto", Format.BRANCH),
    JSR(168, "jsr", Format.BRANCH),
    RET(169, "ret", Format.LOCAL),
    TABLESWITCH(170, "tableswitch", Format.TABLESWITCH),
    LOOKUPSWITCH(171, "lookupswitch", Format.LOOKUPSWITCH),
    IRETURN(172, "ireturn", Format.NONE),
    LRETURN(173, "lreturn", Format.NONE),
    FRETURN(174, "freturn", Format.NONE),
    DRETURN(175, "dreturn", Format.NONE),
    ARETURN(176, "areturn", Format.NONE),
    RETURN(177, "return", Format.NONE),
    GETSTATIC(178, "getstatic", Format.CONSTANT_U2),
    PUTSTATIC(179, "putstatic", Format.CONSTANT_U2),
    GETFIELD(180, "getfield", Format.CONSTANT_U2),
    PUTFIELD(181, "putfield", Format.CONSTANT_U2),
    INVOKEVIRTUAL(182, "invokevirtual", Format.CONSTANT_U2),
    INVOKESPECIAL(183, "invokespecial", Format.CONSTANT_U2),
    INVOKESTATIC(184, "invokestatic", Format.CONSTANT_U2),
    INVOKEINTERFACE(185, "invokeinterface", Format.INVOKEINTERFACE),
    INVOKEDYNAMIC(186, "invokedynamic", Format.INVOKEDYNAMIC),
    NEW(187, "new", Format.CONSTANT_U2),
    NEWARRAY(188, "newarray", Format.NEWARRAY),
    ANEWARRAY(189, "anewarray", Format.CONSTANT_U2),
    ARRAYLENGTH(190, "arraylength", Format.NONE),
    ATHROW(191, "athrow", Format.NONE),
    CHECKCAST(192, "checkcast", Format.CONSTANT_U2),
    INSTANCEOF(193, "instanceof", Format.CONSTANT_U2),
    MONITORENTER(194, "monitorenter", Format.NONE),
    MONITOREXIT(195, "monitorexit", Format.NONE),
    WIDE(196, "wide", Format.WIDE),
    MULTIANEWARRAY(197, "multianewarray", Format.MULTIANEWARRAY),
    IFNULL(198, "ifnull", Format.BRANCH),
    IFNONNULL(199, "ifnonnull", Format.BRANCH),
    GOTO_W(200, "goto_w", Format.BRANCH_WIDE),
    JSR_W(201, "jsr_w", Format.BRANCH_WIDE);

    /** How the bytes after the opcode are laid out. */
    public enum Format {
        /** No operands. */
        NONE,
        /** A signed byte: bipush. */
        BYTE,
        /** A signed 16-bit value: sipush. */
        SHORT,
        /** An unsigned byte constant pool index: ldc. */
        CONSTANT_U1,
        /** An unsigned 16-bit constant pool index. */
        CONSTANT_U2,
        /** An unsigned byte local variable index, or 16 bits after wide. */
        LOCAL,
        /** A local variable index and a signed increment: iinc. */
        IINC,
        /** A signed 16-bit branch offset. */
        BRANCH,
        /** A signed 32-bit branch offset: goto_w and jsr_w. */
        BRANCH_WIDE,
        TABLESWITCH,
        LOOKUPSWITCH,
        /** A 16-bit index, an argument count, and a zero byte. */
        INVOKEINTERFACE,
        /** A 16-bit index and two zero bytes. */
        INVOKEDYNAMIC,
        /** An array type code: newarray. */
        NEWARRAY,
        /** A 16-bit class index and a dimension count. */
        MULTIANEWARRAY,
        /** A prefix that widens the next instruction's operands. */
        WIDE
    }

    private static final Opcode[] BY_CODE = new Opcode[256];

    static {
        for (Opcode op : values()) {
            BY_CODE[op.code] = op;
        }
    }

    private final int code;
    private final String mnemonic;
    private final Format format;

    Opcode(int code, String mnemonic, Format format) {
        this.code = code;
        this.mnemonic = mnemonic;
        this.format = format;
    }

    public int code() {
        return code;
    }

    public String mnemonic() {
        return mnemonic;
    }

    public Format format() {
        return format;
    }

    /** The opcode with this byte value, or {@code null} if it is not a valid opcode. */
    public static Opcode of(int code) {
        return code >= 0 && code < 256 ? BY_CODE[code] : null;
    }
}
