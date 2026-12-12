# jclass

[![CI](https://github.com/lorebrada/jclass/actions/workflows/ci.yml/badge.svg)](https://github.com/lorebrada/jclass/actions/workflows/ci.yml)

A Java class file parser, writer and bytecode disassembler with no dependencies, written against chapters 4 and 6 of the [JVM specification](https://docs.oracle.com/javase/specs/jvms/se21/html/). It reads the constant pool, fields, methods and attributes, decodes all 202 opcodes, prints the result in the same layout as `javap -c`, and writes class files back.

It is checked against the JDK itself. The test suite parses and disassembles every class in the `java.base` module, writes each one back and gets the same bytes, and compares the decoder with `javap` instruction by instruction.

## Usage

Requires Java 21.

```
mvn -B package
java -jar target/jclass-0.1.0.jar Fib.class
java -jar target/jclass-0.1.0.jar -v java.lang.String   # a class name is looked up in the JDK
```

For this source:

```java
static String kind(Object o) {
    return switch (o) {
        case Integer i when i > 0 -> "positive int";
        case Integer i -> "int";
        case String s -> "string of " + s.length();
        default -> "other";
    };
}
```

it prints:

```
  static java.lang.String kind(java.lang.Object);
    Code:
       0: aload_0
       1: dup
       2: invokestatic  #7                  // Method java/util/Objects.requireNonNull:(Ljava/lang/Object;)Ljava/lang/Object;
       5: pop
       6: astore_1
       7: iconst_0
       8: istore_2
       9: aload_1
      10: iload_2
      11: invokedynamic #13,  0             // InvokeDynamic #0:typeSwitch:(Ljava/lang/Object;I)I
      16: tableswitch   { // 0 to 2
                     0: 44
                     1: 66
                     2: 77
               default: 96
          }
      44: aload_1
      45: checkcast     #17                 // class java/lang/Integer
      48: astore_3
      49: aload_3
      50: invokevirtual #19                 // Method java/lang/Integer.intValue:()I
      53: ifgt          61
      56: iconst_1
      57: istore_2
      58: goto          9
      61: ldc           #23                 // String positive int
      ...
```

A pattern `switch` compiles to an `invokedynamic` call to `SwitchBootstraps.typeSwitch`, which returns the index of the first case that matches, starting from the index on the stack. When the `when` guard fails, the code stores 1 in that index and jumps back to offset 9 to try the next case.

From Java:

```java
ClassFile cf = ClassReader.read(Path.of("Fib.class"));
for (Member m : cf.methods()) {
    for (Instruction insn : BytecodeDecoder.decode(m.code().orElseThrow().code())) {
        System.out.println(insn.offset() + " " + insn.opcode().mnemonic());
    }
}

// Replace a string constant and write the class back.
int index = cf.constantPool().utf8Index("hello");
ConstantPool cp = cf.constantPool().with(index, new Constant.Utf8("bonjour"));
byte[] bytes = ClassWriter.write(new ClassFile(cf.minorVersion(), cf.majorVersion(), cp, cf.accessFlags(),
        cf.thisClass(), cf.superClass(), cf.interfaces(), cf.fields(), cf.methods(), cf.attributes()));
```

## What it handles

- All 17 constant pool tags, including `Dynamic`, `InvokeDynamic`, `Module` and `Package`, with every cross-reference checked when the pool is read. Longs and doubles take two slots, and the second one is rejected if anything points at it.
- Modified UTF-8 (JVMS 4.4.7): the null character is two bytes and characters outside the Basic Multilingual Plane are surrogate pairs of three bytes each.
- `tableswitch` and `lookupswitch` padding, which is aligned from the start of the method's code rather than from the instruction, and the `wide` prefix for the instructions it can modify.
- The `Code`, `LineNumberTable`, `SourceFile`, `ConstantValue`, `Exceptions` and `BootstrapMethods` attributes. Others are kept as raw bytes, which is also what a JVM does with attributes it does not know.
- Descriptors turned back into Java syntax, including varargs.

Malformed input raises `ClassFormatException` with an offset or an index: bad magic, truncation at any point, trailing bytes, unknown tags, references to the wrong kind of constant, reserved opcodes, malformed switches.

## How it is tested

- **Written back byte for byte.** Every class in `java.base` is parsed and written out again, and all 7,634 come back identical to the original, 29.8 MB in all. That means the writer keeps the constant pool order, the unusable second slot of each long and double, modified UTF-8, and the raw bytes of attributes it does not parse.
- **Edited classes run.** In one test a string constant is replaced with one containing accented letters, a null character, a snowman and an emoji. In another every line number table is removed. The written classes are loaded with `defineClass`, so the JVM's own verifier checks them, and their methods are called.
- **The whole of `java.base`.** Every class is parsed and disassembled: 7,634 classes, 63,166 methods with code and 1.9 million instructions on JDK 21. For each method the test checks what a verifier would check about the shape of the code. Instructions must be contiguous and end exactly at the code length. Every branch, switch case and exception handler must land on an instruction. Every instruction that names a constant must name one of a kind it accepts: `getfield` a `Fieldref`, `invokeinterface` an `InterfaceMethodref`, `ldc2_w` a `Long`, `Double` or `Dynamic`.
- **Against javap.** A corpus of language features (switches on ints, strings, enums and sealed types, record patterns, lambdas and method references, string concatenation, multi-dimensional arrays, try/catch/finally, `synchronized`, and a method with 300 locals to force `wide`) is compiled with `javac`. A dozen large JDK classes, from `String` to `ConcurrentHashMap`, are used as well. For every method, jclass and `javap -c` must report the same instructions at the same offsets.
- **Unit tests** for the decoder on hand-assembled bytecode, the class reader on compiled samples, descriptors, and the command line.

CI runs the suite with Maven on Java 21.

## Layout

```
ClassReader       parses a class file into a ClassFile record
ClassWriter       writes a ClassFile record back to bytes
ConstantPool      entries, cross-reference checks, javap-style descriptions
Constant          sealed interface with one record per tag
Attribute         parsed attributes, and Raw for the rest
BytecodeDecoder   code array -> List<Instruction>
Opcode            the 202 opcodes and their operand formats
Descriptors       JVM descriptors -> Java types
Disassembler      javap-like text output
Main              command line
```

## Limitations

It writes class files back, and edits like replacing a constant or dropping an attribute work. There is no assembler, though: changing code means editing the byte array and keeping offsets, `max_stack` and the `StackMapTable` right by hand. Annotations, generic signatures, `StackMapTable`, module descriptors and the other attributes outside the list above are kept as raw bytes and not printed. It does not verify types or stack depths, only the structure of the code.

## License

MIT
