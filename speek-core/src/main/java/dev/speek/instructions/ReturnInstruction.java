package dev.speek.instructions;

import dev.speek.ast.AbstractNode;
import dev.speek.ast.Expression;
import dev.speek.ast.Node;
import dev.speek.environment.Environment;
import dev.speek.runtime.ExecutionContext;
import dev.speek.runtime.ReturnSignal;
import java.util.List;

public class ReturnInstruction extends AbstractNode implements Instruction {

    private final Expression<?> value;

    public ReturnInstruction(Expression<?> value, int line, int column) {
        super(line, column);
        this.value = value;
    }

    @Override
    public void execute(Environment<Object> env, ExecutionContext ctx) {
        throw new ReturnSignal(value.evaluate(env, ctx));
    }

    @Override
    public String type() {
        return "GiveBack";
    }

    @Override
    public List<? extends Node> children() {
        return List.of(value);
    }
}
