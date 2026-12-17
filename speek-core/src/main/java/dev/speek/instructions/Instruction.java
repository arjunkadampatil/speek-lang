package dev.speek.instructions;

import dev.speek.ast.Node;
import dev.speek.environment.Environment;
import dev.speek.runtime.ExecutionContext;

public interface Instruction extends Node {

    void execute(Environment<Object> env, ExecutionContext ctx);
}
