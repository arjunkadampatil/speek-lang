package dev.speek.ast;

import dev.speek.environment.Environment;
import dev.speek.error.SpeekException;
import dev.speek.runtime.ExecutionContext;

public class VariableNode extends AbstractNode implements Expression<Object> {

    private final String name;

    public VariableNode(String name, int line, int column) {
        super(line, column);
        this.name = name;
    }

    public String getName() {
        return name;
    }

    @Override
    public Object evaluate(Environment<Object> env, ExecutionContext ctx) {
        if (!env.contains(name)) {
            throw SpeekException.runtime("Variable '" + name + "' has no value yet. Create it first with 'let "
                    + name + " be ...'.", line(), column());
        }
        return env.get(name);
    }

    @Override
    public String type() {
        return "Variable";
    }

    @Override
    public String label() {
        return name;
    }
}
