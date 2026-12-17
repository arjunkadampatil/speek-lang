package dev.speek.ast;

import dev.speek.instructions.Instruction;
import java.util.List;

public record AstView(String type, String label, int line, int column, List<AstView> children) {

    public static AstView of(Node node) {
        return new AstView(node.type(), node.label(), node.line(), node.column(),
                node.children().stream().map(AstView::of).toList());
    }

    public static AstView program(List<Instruction> program) {
        return new AstView("Program", "", 1, 1, program.stream().map(AstView::of).toList());
    }

    public String render() {
        StringBuilder out = new StringBuilder();
        out.append(describe()).append('\n');
        for (int i = 0; i < children.size(); i++) {
            children.get(i).render(out, "", i == children.size() - 1);
        }
        return out.toString();
    }

    private void render(StringBuilder out, String prefix, boolean last) {
        out.append(prefix).append(last ? "`- " : "|- ").append(describe()).append('\n');
        String next = prefix + (last ? "   " : "|  ");
        for (int i = 0; i < children.size(); i++) {
            children.get(i).render(out, next, i == children.size() - 1);
        }
    }

    private String describe() {
        return label.isEmpty() ? type : type + " " + label;
    }
}
