package dev.speek.ast;

import dev.speek.environment.Environment;
import dev.speek.runtime.ExecutionContext;

public interface Expression<T> extends Node {

    T evaluate(Environment<Object> env, ExecutionContext ctx);
}
