package dev.speek.ast;

import java.util.List;

public abstract class AbstractNode implements Node {

    private final int line;
    private final int column;

    protected AbstractNode(int line, int column) {
        this.line = line;
        this.column = column;
    }

    @Override
    public String label() {
        return "";
    }

    @Override
    public List<? extends Node> children() {
        return List.of();
    }

    @Override
    public int line() {
        return line;
    }

    @Override
    public int column() {
        return column;
    }
}
