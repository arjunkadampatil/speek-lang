package dev.speek.instructions;

import dev.speek.ast.AbstractNode;
import dev.speek.ast.CallExpression;
import dev.speek.ast.Node;
import dev.speek.environment.Environment;
import dev.speek.runtime.ExecutionContext;
import java.util.List;

public class CallInstruction extends AbstractNode implements Instruction {

    private final CallExpression call;

    public CallInstruction(CallExpression call) {
        super(call.line(), call.column());
        this.call = call;
    }

    @Override
    public void execute(Environment<Object> env, ExecutionContext ctx) {
        call.evaluate(env, ctx);
    }

    @Override
    public String type() {
        return "CallStatement";
    }

    @Override
    public List<? extends Node> children() {
        return List.of(call);
    }
}
