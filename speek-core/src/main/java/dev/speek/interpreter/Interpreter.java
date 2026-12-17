package dev.speek.interpreter;

import dev.speek.error.SpeekException;
import dev.speek.instructions.Instruction;
import dev.speek.parser.IParser;
import dev.speek.parser.Parser;
import dev.speek.runtime.ExecutionContext;
import dev.speek.runtime.Limits;
import dev.speek.tokenizer.ITokenizer;
import dev.speek.tokenizer.Token;
import dev.speek.tokenizer.Tokenizer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class Interpreter {

    private final Function<String, ITokenizer> tokenizerFactory;
    private final Function<List<Token>, IParser> parserFactory;

    public Interpreter() {
        this(Tokenizer::new, Parser::new);
    }

    public Interpreter(Function<String, ITokenizer> tokenizerFactory, Function<List<Token>, IParser> parserFactory) {
        this.tokenizerFactory = tokenizerFactory;
        this.parserFactory = parserFactory;
    }

    public RunResult analyze(String source) {
        ITokenizer tokenizer = tokenizerFactory.apply(source);
        try {
            tokenizer.tokenize();
        } catch (SpeekException e) {
            return new RunResult(tokenizer.tokens(), List.of(), new ArrayList<>(tokenizer.errors()));
        }
        List<Token> tokens = tokenizer.tokens();

        IParser parser = parserFactory.apply(tokens);
        List<Instruction> program;
        try {
            program = parser.parse();
        } catch (SpeekException e) {
            return new RunResult(tokens, List.of(), new ArrayList<>(parser.errors()));
        }

        return new RunResult(tokens, program, List.of());
    }

    public RunResult run(String source, ExecutionContext ctx) {
        RunResult analysis = analyze(source);
        if (!analysis.ok()) {
            return analysis;
        }
        List<Instruction> program = analysis.program();
        List<SpeekException> errors = new ArrayList<>();
        try {
            for (Instruction instruction : program) {
                ctx.step(instruction);
                instruction.execute(ctx.globals(), ctx);
            }
        } catch (SpeekException e) {
            errors.add(e);
        } catch (StackOverflowError e) {
            errors.add(SpeekException.limit("The program is nested too deeply to run.", 1, 1));
        }
        return new RunResult(analysis.tokens(), program, errors);
    }

    public RunResult run(String source) {
        return run(source, new ExecutionContext(System.out::println, Limits.unlimited()));
    }
}
