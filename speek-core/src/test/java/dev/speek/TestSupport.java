package dev.speek;

import dev.speek.error.SpeekException;
import dev.speek.interpreter.Interpreter;
import dev.speek.interpreter.RunResult;
import dev.speek.runtime.ExecutionContext;
import dev.speek.runtime.Limits;
import java.util.ArrayList;
import java.util.List;

public final class TestSupport {

    private TestSupport() {
    }

    public static List<String> run(String source) {
        return run(source, Limits.unlimited());
    }

    public static List<String> run(String source, Limits limits) {
        List<String> out = new ArrayList<>();
        RunResult result = new Interpreter().run(source, new ExecutionContext(out::add, limits));
        if (!result.ok()) {
            throw result.errors().get(0);
        }
        return out;
    }

    public static SpeekException fail(String source) {
        return fail(source, Limits.unlimited());
    }

    public static SpeekException fail(String source, Limits limits) {
        RunResult result = new Interpreter().run(source, new ExecutionContext(line -> { }, limits));
        if (result.ok()) {
            throw new AssertionError("Expected an error but the program ran fine");
        }
        return result.errors().get(0);
    }
}
