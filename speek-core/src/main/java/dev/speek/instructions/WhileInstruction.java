package dev.speek.instructions;

import dev.speek.ast.AbstractNode;
import dev.speek.ast.Expression;
import dev.speek.ast.Node;
import dev.speek.environment.Environment;
import dev.speek.error.SpeekException;
import dev.speek.runtime.ExecutionContext;
import dev.speek.runtime.Values;
import java.util.List;

public class WhileInstruction extends AbstractNode implements Instruction {

    private final Expression<?> condition;
    private final Block body;

    public WhileInstruction(Expression<?> condition, Block body, int line, int column) {
        super(line, column);
        this.condition = condition;
        this.body = body;
    }

    @Override
    public void execute(Environment<Object> env, ExecutionContext ctx) {
        while (test(env, ctx)) {
            ctx.loopIteration(this);
            body.execute(env, ctx);
        }
    }

    private boolean test(Environment<Object> env, ExecutionContext ctx) {
        Object result = condition.evaluate(env, ctx);
        if (result instanceof Boolean b) {
            return b;
        }
        throw SpeekException.runtime("A 'while' needs a true/false test but got " + Values.describe(result) + ".",
                condition.line(), condition.column());
    }

    @Override
    public String type() {
        return "While";
    }

    @Override
    public List<? extends Node> children() {
        return List.of(condition, body);
    }
}
