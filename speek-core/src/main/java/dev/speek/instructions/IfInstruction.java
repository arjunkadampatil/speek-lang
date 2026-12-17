package dev.speek.instructions;

import dev.speek.ast.AbstractNode;
import dev.speek.ast.Expression;
import dev.speek.ast.Node;
import dev.speek.environment.Environment;
import dev.speek.error.SpeekException;
import dev.speek.runtime.ExecutionContext;
import dev.speek.runtime.Values;
import java.util.ArrayList;
import java.util.List;

public class IfInstruction extends AbstractNode implements Instruction {

    private final Expression<?> condition;
    private final Block thenBlock;
    private final Block elseBlock;

    public IfInstruction(Expression<?> condition, Block thenBlock, Block elseBlock, int line, int column) {
        super(line, column);
        this.condition = condition;
        this.thenBlock = thenBlock;
        this.elseBlock = elseBlock;
    }

    @Override
    public void execute(Environment<Object> env, ExecutionContext ctx) {
        Object result = condition.evaluate(env, ctx);
        if (!(result instanceof Boolean test)) {
            throw SpeekException.runtime("An 'if' needs a true/false test but got " + Values.describe(result) + ".",
                    condition.line(), condition.column());
        }
        if (test) {
            thenBlock.execute(env, ctx);
        } else if (elseBlock != null) {
            elseBlock.execute(env, ctx);
        }
    }

    @Override
    public String type() {
        return "If";
    }

    @Override
    public List<? extends Node> children() {
        List<Node> nodes = new ArrayList<>(List.of(condition, thenBlock));
        if (elseBlock != null) {
            nodes.add(elseBlock);
        }
        return nodes;
    }
}
