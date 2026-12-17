package dev.speek.instructions;

import dev.speek.ast.AbstractNode;
import dev.speek.ast.Node;
import dev.speek.environment.Environment;
import dev.speek.runtime.ExecutionContext;
import java.util.List;

public class DefineInstruction extends AbstractNode implements Instruction {

    private final String name;
    private final List<String> parameters;
    private final Block body;

    public DefineInstruction(String name, List<String> parameters, Block body, int line, int column) {
        super(line, column);
        this.name = name;
        this.parameters = parameters;
        this.body = body;
    }

    public String name() {
        return name;
    }

    public List<String> parameters() {
        return parameters;
    }

    public Block body() {
        return body;
    }

    @Override
    public void execute(Environment<Object> env, ExecutionContext ctx) {
        ctx.define(this);
    }

    @Override
    public String type() {
        return "Define";
    }

    @Override
    public String label() {
        return name + "(" + String.join(", ", parameters) + ")";
    }

    @Override
    public List<? extends Node> children() {
        return List.of(body);
    }
}
