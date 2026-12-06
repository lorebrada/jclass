package io.github.lorebrada.jclass;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Command-line entry point: {@code java -jar jclass.jar [-v] <file.class | class.name>...}. */
public final class Main {
    static final String USAGE = """
            usage: jclass [-v] <file.class | fully.qualified.ClassName>...

            Disassemble class files. A name that is not a file is looked up on the
            class path and in the JDK's own modules, so `jclass java.lang.String` works.

              -v, --verbose   also print versions, flags, the constant pool and line numbers
              -h, --help      show this message
            """;

    private Main() {}

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        boolean verbose = false;
        List<String> inputs = new ArrayList<>();
        for (String a : args) {
            switch (a) {
                case "-v", "--verbose" -> verbose = true;
                case "-h", "--help" -> {
                    out.print(USAGE);
                    return 0;
                }
                default -> {
                    if (a.startsWith("-")) {
                        err.println("jclass: unknown option " + a);
                        err.print(USAGE);
                        return 2;
                    }
                    inputs.add(a);
                }
            }
        }
        if (inputs.isEmpty()) {
            err.print(USAGE);
            return 2;
        }
        int status = 0;
        for (String input : inputs) {
            try {
                ClassFile cf = ClassReader.parse(readInput(input));
                out.print(Disassembler.disassemble(cf, verbose));
            } catch (IOException | ClassFormatException e) {
                err.println("jclass: " + input + ": " + e.getMessage());
                status = 1;
            }
        }
        return status;
    }

    static byte[] readInput(String input) throws IOException {
        Path path = Path.of(input);
        if (Files.isRegularFile(path)) {
            return Files.readAllBytes(path);
        }
        String resource = input.replace('.', '/') + ".class";
        try (InputStream in = ClassLoader.getSystemResourceAsStream(resource)) {
            if (in == null) {
                throw new IOException("no such file or class");
            }
            return in.readAllBytes();
        }
    }
}
