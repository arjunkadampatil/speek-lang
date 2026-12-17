package dev.speek.instructions;

import dev.speek.ast.AbstractNode;
import dev.speek.ast.Expression;
import dev.speek.ast.Node;
import dev.speek.environment.Environment;
import dev.speek.error.SpeekException;
import dev.speek.runtime.ExecutionContext;
import dev.speek.runtime.Values;
import java.util.List;

public class RepeatInstruction extends AbstractNode implements Instruction {

    private final Expression<?> count;
    private final Block body;

    public RepeatInstruction(Expression<?> count, Block body, int line, int column) {
        super(line, column);
        this.count = count;
        this.body = body;
    }

    @Override
    public void execute(Environment<Object> env, ExecutionContext ctx) {
        Object value = count.evaluate(env, ctx);
        if (!(value instanceof Double d) || d < 0 || d != Math.rint(d)) {
            throw SpeekException.runtime("'repeat' needs a whole number of zero or more, but got "
                    + Values.describe(value) + ".", count.line(), count.column());
        }
        for (long i = 0; i < d; i++) {
            ctx.loopIteration(this);
            body.execute(env, ctx);
        }
    }

    @Override
    public String type() {
        return "Repeat";
    }

    @Override
    public List<? extends Node> children() {
        return List.of(count, body);
    }
}
