package dev.speek.runtime;

import dev.speek.ast.Node;
import dev.speek.environment.Environment;
import dev.speek.error.SpeekException;
import dev.speek.instructions.DefineInstruction;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class ExecutionContext {

    private final Consumer<String> sink;
    private final Limits limits;
    private final long deadline;
    private final Map<String, DefineInstruction> functions = new HashMap<>();
    private final Environment<Object> globals = new Environment<>();
    private long loopIterations;
    private long outputChars;
    private int depth;

    public ExecutionContext(Consumer<String> sink, Limits limits) {
        this.sink = sink;
        this.limits = limits;
        this.deadline = limits.timeoutMillis() > 0
                ? System.nanoTime() + limits.timeoutMillis() * 1_000_000L
                : 0;
    }

    public Environment<Object> globals() {
        return globals;
    }

    public void print(String text, Node at) {
        outputChars += text.length() + 1L;
        if (outputChars > limits.maxOutputChars()) {
            throw SpeekException.limit("Output is longer than " + limits.maxOutputChars() + " characters.",
                    at.line(), at.column());
        }
        sink.accept(text);
    }

    public void step(Node at) {
        if (Thread.currentThread().isInterrupted()) {
            throw SpeekException.limit("The program was stopped.", at.line(), at.column());
        }
        checkDeadline(at);
    }

    public void loopIteration(Node at) {
        if (++loopIterations > limits.maxLoopIterations()) {
            throw SpeekException.limit("Loops ran more than " + limits.maxLoopIterations()
                    + " times in total. Is there a loop that never ends?", at.line(), at.column());
        }
        checkDeadline(at);
    }

    public void checkString(String text, Node at) {
        if (text.length() > limits.maxStringLength()) {
            throw SpeekException.limit("Text is longer than " + limits.maxStringLength() + " characters.",
                    at.line(), at.column());
        }
    }

    public void define(DefineInstruction function) {
        functions.put(function.name(), function);
    }

    public DefineInstruction function(String name) {
        return functions.get(name);
    }

    public void enterCall(Node at) {
        if (++depth > limits.maxCallDepth()) {
            throw SpeekException.limit("Functions called each other more than " + limits.maxCallDepth()
                    + " levels deep. Does a function call itself without stopping?", at.line(), at.column());
        }
    }

    public void exitCall() {
        depth--;
    }

    private void checkDeadline(Node at) {
        if (deadline != 0 && System.nanoTime() > deadline) {
            throw SpeekException.limit("The program ran for more than " + limits.timeoutMillis() + " ms.",
                    at.line(), at.column());
        }
    }
}
