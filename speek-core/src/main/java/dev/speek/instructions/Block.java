package dev.speek.instructions;

import dev.speek.ast.AbstractNode;
import dev.speek.environment.Environment;
import dev.speek.runtime.ExecutionContext;
import java.util.List;

public class Block extends AbstractNode {

    private final String name;
    private final List<Instruction> body;

    public Block(String name, List<Instruction> body, int line, int column) {
        super(line, column);
        this.name = name;
        this.body = body;
    }

    public void execute(Environment<Object> env, ExecutionContext ctx) {
        for (Instruction instruction : body) {
            ctx.step(instruction);
            instruction.execute(env, ctx);
        }
    }

    @Override
    public String type() {
        return "Block";
    }

    @Override
    public String label() {
        return name;
    }

    @Override
    public List<Instruction> children() {
        return body;
    }
}
