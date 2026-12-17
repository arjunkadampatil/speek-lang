package dev.speek.instructions;

import dev.speek.ast.AbstractNode;
import dev.speek.ast.Expression;
import dev.speek.ast.Node;
import dev.speek.environment.Environment;
import dev.speek.runtime.ExecutionContext;
import dev.speek.runtime.Values;
import java.util.List;

public class PrintInstruction extends AbstractNode implements Instruction {

    private final Expression<?> expression;

    public PrintInstruction(Expression<?> expression, int line, int column) {
        super(line, column);
        this.expression = expression;
    }

    @Override
    public void execute(Environment<Object> env, ExecutionContext ctx) {
        ctx.print(Values.format(expression.evaluate(env, ctx)), this);
    }

    @Override
    public String type() {
        return "Say";
    }

    @Override
    public List<? extends Node> children() {
        return List.of(expression);
    }
}
