package io.github.lorebrada.jclass;

import java.util.List;
import java.util.Optional;

/** A field or a method: they share the same layout (JVMS 4.5 and 4.6). */
public record Member(int accessFlags, int nameIndex, int descriptorIndex, List<Attribute> attributes) {
    public String name(ConstantPool cp) {
        return cp.utf8(nameIndex);
    }

    public String descriptor(ConstantPool cp) {
        return cp.utf8(descriptorIndex);
    }

    /** The method's Code attribute; absent for abstract and native methods and for fields. */
    public Optional<Attribute.Code> code() {
        return attributes.stream()
                .filter(a -> a instanceof Attribute.Code)
                .map(a -> (Attribute.Code) a)
                .findFirst();
    }
}
