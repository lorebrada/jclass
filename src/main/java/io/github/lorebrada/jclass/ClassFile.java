package io.github.lorebrada.jclass;

import java.util.List;
import java.util.Optional;

/** A parsed class file (JVMS 4.1). */
public record ClassFile(
        int minorVersion,
        int majorVersion,
        ConstantPool constantPool,
        int accessFlags,
        int thisClass,
        int superClass,
        int[] interfaces,
        List<Member> fields,
        List<Member> methods,
        List<Attribute> attributes) {

    /** Internal name of this class, such as {@code java/util/ArrayList}. */
    public String name() {
        return constantPool.className(thisClass);
    }

    /** Internal name of the superclass; absent only for {@code java/lang/Object} and module-info. */
    public Optional<String> superName() {
        return superClass == 0 ? Optional.empty() : Optional.of(constantPool.className(superClass));
    }

    public List<String> interfaceNames() {
        return java.util.Arrays.stream(interfaces).mapToObj(constantPool::className).toList();
    }

    public Optional<String> sourceFile() {
        return attributes.stream()
                .filter(a -> a instanceof Attribute.SourceFile)
                .map(a -> constantPool.utf8(((Attribute.SourceFile) a).sourceFileIndex()))
                .findFirst();
    }

    /** The Java SE release that introduced this class file version: 52 is Java 8, 65 is Java 21. */
    public int javaRelease() {
        return majorVersion >= 49 ? majorVersion - 44 : 0;
    }
}
