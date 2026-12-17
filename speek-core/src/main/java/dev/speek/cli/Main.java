package dev.speek.cli;

import dev.speek.ast.AstView;
import dev.speek.error.ErrorFormatter;
import dev.speek.error.SpeekException;
import dev.speek.interpreter.Interpreter;
import dev.speek.interpreter.RunResult;
import dev.speek.runtime.ExecutionContext;
import dev.speek.runtime.Limits;
import dev.speek.tokenizer.Token;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {

    private static final String USAGE = String.join(System.lineSeparator(),
            "Usage: speek [--tokens] [--ast] <program.speek>",
            "",
            "  --tokens   print the token table instead of running the program",
            "  --ast      print the syntax tree instead of running the program",
            "  --help     show this message");

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        boolean tokens = false;
        boolean ast = false;
        String file = null;
        for (String arg : args) {
            switch (arg) {
                case "--tokens" -> tokens = true;
                case "--ast" -> ast = true;
                case "--help", "-h" -> {
                    out.println(USAGE);
                    return 0;
                }
                default -> {
                    if (arg.startsWith("--") || file != null) {
                        err.println("Unknown or extra argument: " + arg);
                        err.println(USAGE);
                        return 2;
                    }
                    file = arg;
                }
            }
        }
        if (file == null) {
            err.println(USAGE);
            return 2;
        }

        String source;
        try {
            source = Files.readString(Path.of(file), StandardCharsets.UTF_8);
        } catch (IOException e) {
            err.println("Could not read '" + file + "'. Check that the file exists.");
            return 2;
        }

        boolean inspect = tokens || ast;
        Interpreter interpreter = new Interpreter();
        RunResult result = inspect
                ? interpreter.analyze(source)
                : interpreter.run(source, new ExecutionContext(out::println, Limits.unlimited()));

        if (tokens) {
            out.println(String.format("%-6s %-6s %-12s %s", "LINE", "COL", "TYPE", "VALUE"));
            for (Token t : result.tokens()) {
                out.println(String.format("%-6d %-6d %-12s %s", t.line(), t.column(), t.type(),
                        t.value().replace("\n", "\\n")));
            }
        }
        if (ast && result.ok()) {
            out.print(AstView.program(result.program()).render());
        }
        for (SpeekException error : result.errors()) {
            err.println(ErrorFormatter.format(error, source));
        }
        return result.ok() ? 0 : 1;
    }
}
