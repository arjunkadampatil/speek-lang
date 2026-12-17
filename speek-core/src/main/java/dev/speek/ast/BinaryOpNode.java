package dev.speek.ast;

import dev.speek.environment.Environment;
import dev.speek.error.SpeekException;
import dev.speek.runtime.ExecutionContext;
import dev.speek.runtime.Values;
import java.util.List;

public class BinaryOpNode extends AbstractNode implements Expression<Object> {

    private final Expression<?> left;
    private final String operator;
    private final Expression<?> right;

    public BinaryOpNode(Expression<?> left, String operator, Expression<?> right, int line, int column) {
        super(line, column);
        this.left = left;
        this.operator = operator;
        this.right = right;
    }

    @Override
    public Object evaluate(Environment<Object> env, ExecutionContext ctx) {
        Object a = left.evaluate(env, ctx);
        Object b = right.evaluate(env, ctx);
        switch (operator) {
            case "+":
                if (a instanceof String || b instanceof String) {
                    String joined = Values.format(a) + Values.format(b);
                    ctx.checkString(joined, this);
                    return joined;
                }
                return number(a) + number(b);
            case "-":
                return number(a) - number(b);
            case "*":
                return number(a) * number(b);
            case "/":
                double divisor = number(b);
                if (divisor == 0) {
                    throw SpeekException.runtime("Cannot divide by zero.", line(), column());
                }
                return number(a) / divisor;
            case ">":
                return number(a) > number(b);
            case "<":
                return number(a) < number(b);
            case ">=":
                return number(a) >= number(b);
            case "<=":
                return number(a) <= number(b);
            case "==":
                return a == null ? b == null : a.equals(b);
            case "!=":
                return !(a == null ? b == null : a.equals(b));
            default:
                throw SpeekException.runtime("Unknown operator '" + operator + "'.", line(), column());
        }
    }

    private double number(Object value) {
        if (value instanceof Double d) {
            return d;
        }
        throw SpeekException.runtime("Expected a number for '" + operator + "' but found "
                + Values.describe(value) + ".", line(), column());
    }

    @Override
    public String type() {
        return "BinaryOp";
    }

    @Override
    public String label() {
        return operator;
    }

    @Override
    public List<? extends Node> children() {
        return List.of(left, right);
    }
}
