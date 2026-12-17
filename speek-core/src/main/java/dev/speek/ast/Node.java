package dev.speek.ast;

import java.util.List;

public interface Node {

    String type();

    String label();

    List<? extends Node> children();

    int line();

    int column();
}
