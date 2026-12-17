package dev.speek.parser;

import dev.speek.ast.BinaryOpNode;
import dev.speek.ast.CallExpression;
import dev.speek.ast.Expression;
import dev.speek.ast.NegateNode;
import dev.speek.ast.NumberNode;
import dev.speek.ast.StringNode;
import dev.speek.ast.VariableNode;
import dev.speek.error.SpeekException;
import dev.speek.instructions.AssignInstruction;
import dev.speek.instructions.Block;
import dev.speek.instructions.CallInstruction;
import dev.speek.instructions.DefineInstruction;
import dev.speek.instructions.IfInstruction;
import dev.speek.instructions.Instruction;
import dev.speek.instructions.PrintInstruction;
import dev.speek.instructions.RepeatInstruction;
import dev.speek.instructions.ReturnInstruction;
import dev.speek.instructions.WhileInstruction;
import dev.speek.tokenizer.Token;
import dev.speek.tokenizer.TokenType;
import java.util.ArrayList;
import java.util.List;

public class Parser implements IParser {

    private static final int MAX_ERRORS = 20;
    private static final int MAX_DEPTH = 100;

    private final List<Token> tokens;
    private final List<SpeekException> errors = new ArrayList<>();
    private int pos;
    private int depth;
    private int functionDepth;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    @Override
    public List<SpeekException> errors() {
        return errors;
    }

    @Override
    public List<Instruction> parse() {
        List<Instruction> program = new ArrayList<>();
        while (!isAtEnd() && errors.size() < MAX_ERRORS) {
            if (check(TokenType.NEWLINE)) {
                advance();
                continue;
            }
            parseInto(program);
        }
        if (!errors.isEmpty()) {
            throw errors.get(0);
        }
        return program;
    }

    private void parseInto(List<Instruction> target) {
        try {
            target.add(parseStatement());
        } catch (SpeekException e) {
            errors.add(e);
            recover();
        }
    }

    private void recover() {
        int start = pos;
        while (!isAtEnd() && !check(TokenType.NEWLINE)) {
            advance();
        }
        if (check(TokenType.NEWLINE)) {
            advance();
        }
        if (check(TokenType.INDENT)) {
            skipBlock();
        }
        if (pos == start && !isAtEnd()) {
            advance();
        }
    }

    private void skipBlock() {
        int level = 0;
        while (!isAtEnd()) {
            TokenType type = advance().type();
            if (type == TokenType.INDENT) {
                level++;
            } else if (type == TokenType.DEDENT && --level == 0) {
                return;
            }
        }
    }

    private Instruction parseStatement() {
        Token t = peek();
        switch (t.type()) {
            case LET:
                return parseLet();
            case SAY:
                return parseSay();
            case IF:
                return parseIf();
            case REPEAT:
                return parseRepeat();
            case WHILE:
                return parseWhile();
            case DEFINE:
                return parseDefine();
            case GIVE:
                return parseGiveBack();
            case CALL:
                CallExpression call = parseCall();
                endOfStatement();
                return new CallInstruction(call);
            case INDENT:
                throw error(t, "Unexpected indentation. Only lines after 'if', 'while', 'repeat' or 'define' "
                        + "should be indented.");
            default:
                throw error(t, "A line should start with let, say, if, repeat, while, define, call or give back, "
                        + "but found " + describe(t) + ".");
        }
    }

    private Instruction parseLet() {
        Token let = advance();
        Token name = consume(TokenType.IDENTIFIER, "Expected a variable name after 'let'");
        consume(TokenType.BE, "Expected 'be' after '" + name.value() + "', like: let " + name.value() + " be 10");
        Expression<?> value = parseExpression();
        endOfStatement();
        return new AssignInstruction(name.value(), value, let.line(), let.column());
    }

    private Instruction parseSay() {
        Token say = advance();
        Expression<?> value = parseExpression();
        endOfStatement();
        return new PrintInstruction(value, say.line(), say.column());
    }

    private Instruction parseIf() {
        Token start = advance();
        Expression<?> condition = parseExpression();
        consume(TokenType.THEN, "Expected 'then' at the end of the condition");
        endOfLine();
        Block thenBlock = parseBlock("then");
        Block elseBlock = null;
        if (check(TokenType.ELSE)) {
            Token elseToken = advance();
            if (check(TokenType.IF)) {
                Instruction nested = parseIf();
                elseBlock = new Block("else", List.of(nested), elseToken.line(), elseToken.column());
            } else {
                endOfLine();
                elseBlock = parseBlock("else");
            }
        }
        return new IfInstruction(condition, thenBlock, elseBlock, start.line(), start.column());
    }

    private Instruction parseRepeat() {
        Token start = advance();
        Expression<?> count = parseExpression();
        consume(TokenType.TIMES, "Expected 'times' after the number, like: repeat 3 times");
        endOfLine();
        return new RepeatInstruction(count, parseBlock("body"), start.line(), start.column());
    }

    private Instruction parseWhile() {
        Token start = advance();
        Expression<?> condition = parseExpression();
        endOfLine();
        return new WhileInstruction(condition, parseBlock("body"), start.line(), start.column());
    }

    private Instruction parseDefine() {
        Token start = advance();
        Token name = consume(TokenType.IDENTIFIER, "Expected a function name after 'define'");
        List<String> parameters = new ArrayList<>();
        if (check(TokenType.WITH)) {
            advance();
            do {
                Token parameter = consume(TokenType.IDENTIFIER, "Expected a parameter name");
                if (parameters.contains(parameter.value())) {
                    throw error(parameter, "Parameter '" + parameter.value() + "' is listed twice.");
                }
                parameters.add(parameter.value());
            } while (matchSeparator());
        }
        endOfLine();
        functionDepth++;
        try {
            return new DefineInstruction(name.value(), parameters, parseBlock("body"), start.line(), start.column());
        } finally {
            functionDepth--;
        }
    }

    private Instruction parseGiveBack() {
        Token start = advance();
        consume(TokenType.BACK, "Expected 'back' after 'give', like: give back result");
        if (functionDepth == 0) {
            throw error(start, "'give back' can only be used inside a function.");
        }
        Expression<?> value = parseExpression();
        endOfStatement();
        return new ReturnInstruction(value, start.line(), start.column());
    }

    private Block parseBlock(String name) {
        Token first = peek();
        if (!check(TokenType.INDENT)) {
            throw error(first, "Expected an indented block here. Indent the lines that belong to this statement.");
        }
        advance();
        enter(first);
        List<Instruction> body = new ArrayList<>();
        while (!isAtEnd() && !check(TokenType.DEDENT) && errors.size() < MAX_ERRORS) {
            if (check(TokenType.NEWLINE)) {
                advance();
                continue;
            }
            parseInto(body);
        }
        depth--;
        if (check(TokenType.DEDENT)) {
            advance();
        }
        return new Block(name, body, first.line(), first.column());
    }

    private Expression<?> parseExpression() {
        enter(peek());
        try {
            return parseComparison();
        } finally {
            depth--;
        }
    }

    private Expression<?> parseComparison() {
        Expression<?> left = parseAdditive();
        Token at = peek();
        String operator = matchComparison();
        if (operator == null) {
            return left;
        }
        Expression<?> right = parseAdditive();
        return new BinaryOpNode(left, operator, right, at.line(), at.column());
    }

    private String matchComparison() {
        switch (peek().type()) {
            case EQUAL_EQUAL:
                advance();
                return "==";
            case BANG_EQUAL:
                advance();
                return "!=";
            case LT:
                advance();
                return "<";
            case GT:
                advance();
                return ">";
            case LTE:
                advance();
                return "<=";
            case GTE:
                advance();
                return ">=";
            case IS:
                advance();
                return parseWordComparison();
            default:
                return null;
        }
    }

    private String parseWordComparison() {
        Token t = peek();
        String expected = "Expected 'greater than', 'less than', 'at least', 'at most', 'equal to' or "
                + "'not equal to' after 'is'";
        switch (t.type()) {
            case GREATER:
                advance();
                consume(TokenType.THAN, "Expected 'than' after 'greater'");
                return ">";
            case LESS:
                advance();
                consume(TokenType.THAN, "Expected 'than' after 'less'");
                return "<";
            case AT:
                advance();
                if (match(TokenType.LEAST)) {
                    return ">=";
                }
                consume(TokenType.MOST, "Expected 'least' or 'most' after 'at'");
                return "<=";
            case EQUAL:
                advance();
                consume(TokenType.TO, "Expected 'to' after 'equal'");
                return "==";
            case NOT:
                advance();
                consume(TokenType.EQUAL, "Expected 'equal to' after 'not'");
                consume(TokenType.TO, "Expected 'to' after 'equal'");
                return "!=";
            default:
                throw error(t, expected);
        }
    }

    private Expression<?> parseAdditive() {
        Expression<?> left = parseTerm();
        while (check(TokenType.PLUS) || check(TokenType.MINUS)) {
            Token op = advance();
            left = new BinaryOpNode(left, op.value(), parseTerm(), op.line(), op.column());
        }
        return left;
    }

    private Expression<?> parseTerm() {
        Expression<?> left = parseUnary();
        while (check(TokenType.STAR) || check(TokenType.SLASH)) {
            Token op = advance();
            left = new BinaryOpNode(left, op.value(), parseUnary(), op.line(), op.column());
        }
        return left;
    }

    private Expression<?> parseUnary() {
        if (check(TokenType.MINUS)) {
            Token minus = advance();
            enter(minus);
            try {
                return new NegateNode(parseUnary(), minus.line(), minus.column());
            } finally {
                depth--;
            }
        }
        return parsePrimary();
    }

    private Expression<?> parsePrimary() {
        Token t = peek();
        switch (t.type()) {
            case NUMBER:
                advance();
                return new NumberNode(Double.parseDouble(t.value()), t.line(), t.column());
            case STRING:
                advance();
                return new StringNode(t.value(), t.line(), t.column());
            case IDENTIFIER:
                advance();
                return new VariableNode(t.value(), t.line(), t.column());
            case CALL:
                return parseCall();
            case LPAREN:
                advance();
                Expression<?> inner = parseExpression();
                consume(TokenType.RPAREN, "Expected ')' to close the bracket");
                return inner;
            default:
                throw error(t, "Expected a number, text, variable or 'call', but found " + describe(t) + ".");
        }
    }

    private CallExpression parseCall() {
        Token call = advance();
        Token name = consume(TokenType.IDENTIFIER, "Expected a function name after 'call'");
        List<Expression<?>> arguments = new ArrayList<>();
        if (check(TokenType.WITH)) {
            advance();
            do {
                arguments.add(parseExpression());
            } while (matchSeparator());
        }
        return new CallExpression(name.value(), arguments, call.line(), call.column());
    }

    private boolean matchSeparator() {
        return match(TokenType.AND) || match(TokenType.COMMA);
    }

    private void enter(Token at) {
        if (++depth > MAX_DEPTH) {
            throw error(at, "This is nested too deeply. Split it into smaller steps.");
        }
    }

    private void endOfStatement() {
        endOfLine();
    }

    private void endOfLine() {
        if (check(TokenType.NEWLINE)) {
            advance();
        } else if (!isAtEnd() && !check(TokenType.DEDENT)) {
            throw error(peek(), "Unexpected " + describe(peek()) + ". Each statement goes on its own line.");
        }
    }

    private Token peek() {
        return tokens.get(pos);
    }

    private Token advance() {
        Token t = tokens.get(pos);
        if (!isAtEnd()) {
            pos++;
        }
        return t;
    }

    private boolean check(TokenType type) {
        return peek().type() == type;
    }

    private boolean match(TokenType type) {
        if (check(type)) {
            advance();
            return true;
        }
        return false;
    }

    private Token consume(TokenType expected, String message) {
        if (check(expected)) {
            return advance();
        }
        throw error(peek(), message + ", but found " + describe(peek()) + ".");
    }

    private boolean isAtEnd() {
        return peek().type() == TokenType.EOF;
    }

    private SpeekException error(Token at, String message) {
        return SpeekException.syntax(message, at.line(), at.column());
    }

    private static String describe(Token t) {
        return switch (t.type()) {
            case NEWLINE -> "the end of the line";
            case EOF -> "the end of the program";
            case INDENT -> "an indented line";
            case DEDENT -> "the end of the block";
            case STRING -> "the text \"" + t.value() + "\"";
            default -> "'" + t.value() + "'";
        };
    }
}
