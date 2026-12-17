package dev.speek.ast;

import dev.speek.environment.Environment;
import dev.speek.error.SpeekException;
import dev.speek.runtime.ExecutionContext;
import dev.speek.runtime.Values;
import java.util.List;

public class NegateNode extends AbstractNode implements Expression<Double> {

    private final Expression<?> operand;

    public NegateNode(Expression<?> operand, int line, int column) {
        super(line, column);
        this.operand = operand;
    }

    @Override
    public Double evaluate(Environment<Object> env, ExecutionContext ctx) {
        Object value = operand.evaluate(env, ctx);
        if (value instanceof Double d) {
            return -d;
        }
        throw SpeekException.runtime("Only a number can be negated, but this is " + Values.describe(value) + ".",
                line(), column());
    }

    @Override
    public String type() {
        return "Negate";
    }

    @Override
    public String label() {
        return "-";
    }

    @Override
    public List<? extends Node> children() {
        return List.of(operand);
    }
}
