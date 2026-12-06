package io.github.lorebrada.jclass;

/** Thrown when the input is not a well-formed class file. */
public final class ClassFormatException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ClassFormatException(String message) {
        super(message);
    }
}
