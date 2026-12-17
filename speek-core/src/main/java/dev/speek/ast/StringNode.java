package dev.speek.ast;

import dev.speek.environment.Environment;
import dev.speek.runtime.ExecutionContext;

public class StringNode extends AbstractNode implements Expression<String> {

    private final String value;

    public StringNode(String value, int line, int column) {
        super(line, column);
        this.value = value;
    }

    @Override
    public String evaluate(Environment<Object> env, ExecutionContext ctx) {
        return value;
    }

    @Override
    public String type() {
        return "String";
    }

    @Override
    public String label() {
        return "\"" + value + "\"";
    }
}
