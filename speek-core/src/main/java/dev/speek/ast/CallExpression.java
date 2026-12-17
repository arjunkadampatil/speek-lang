package dev.speek.ast;

import dev.speek.environment.Environment;
import dev.speek.error.SpeekException;
import dev.speek.instructions.DefineInstruction;
import dev.speek.runtime.ExecutionContext;
import dev.speek.runtime.ReturnSignal;
import java.util.ArrayList;
import java.util.List;

public class CallExpression extends AbstractNode implements Expression<Object> {

    private final String name;
    private final List<Expression<?>> arguments;

    public CallExpression(String name, List<Expression<?>> arguments, int line, int column) {
        super(line, column);
        this.name = name;
        this.arguments = arguments;
    }

    @Override
    public Object evaluate(Environment<Object> env, ExecutionContext ctx) {
        DefineInstruction function = ctx.function(name);
        if (function == null) {
            throw SpeekException.runtime("There is no function called '" + name
                    + "'. Create it first with 'define " + name + " ...'.", line(), column());
        }
        List<String> parameters = function.parameters();
        if (parameters.size() != arguments.size()) {
            throw SpeekException.runtime("'" + name + "' needs " + count(parameters.size()) + " but got "
                    + count(arguments.size()) + ".", line(), column());
        }
        List<Object> values = new ArrayList<>();
        for (Expression<?> argument : arguments) {
            values.add(argument.evaluate(env, ctx));
        }
        ctx.enterCall(this);
        try {
            Environment<Object> local = new Environment<>(ctx.globals());
            for (int i = 0; i < parameters.size(); i++) {
                local.declare(parameters.get(i), values.get(i));
            }
            function.body().execute(local, ctx);
            return null;
        } catch (ReturnSignal signal) {
            return signal.value();
        } finally {
            ctx.exitCall();
        }
    }

    private static String count(int n) {
        return n + (n == 1 ? " value" : " values");
    }

    @Override
    public String type() {
        return "Call";
    }

    @Override
    public String label() {
        return name;
    }

    @Override
    public List<? extends Node> children() {
        return arguments;
    }
}
