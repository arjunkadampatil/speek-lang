package dev.speek.instructions;

import dev.speek.ast.AbstractNode;
import dev.speek.ast.Expression;
import dev.speek.ast.Node;
import dev.speek.environment.Environment;
import dev.speek.runtime.ExecutionContext;
import java.util.List;

public class AssignInstruction extends AbstractNode implements Instruction {

    private final String variableName;
    private final Expression<?> expression;

    public AssignInstruction(String variableName, Expression<?> expression, int line, int column) {
        super(line, column);
        this.variableName = variableName;
        this.expression = expression;
    }

    @Override
    public void execute(Environment<Object> env, ExecutionContext ctx) {
        env.set(variableName, expression.evaluate(env, ctx));
    }

    @Override
    public String type() {
        return "Let";
    }

    @Override
    public String label() {
        return variableName;
    }

    @Override
    public List<? extends Node> children() {
        return List.of(expression);
    }
}
