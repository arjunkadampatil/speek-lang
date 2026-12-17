package dev.speek.ast;

import dev.speek.environment.Environment;
import dev.speek.runtime.ExecutionContext;
import dev.speek.runtime.Values;

public class NumberNode extends AbstractNode implements Expression<Double> {

    private final double value;

    public NumberNode(double value, int line, int column) {
        super(line, column);
        this.value = value;
    }

    @Override
    public Double evaluate(Environment<Object> env, ExecutionContext ctx) {
        return value;
    }

    @Override
    public String type() {
        return "Number";
    }

    @Override
    public String label() {
        return Values.format(value);
    }
}
