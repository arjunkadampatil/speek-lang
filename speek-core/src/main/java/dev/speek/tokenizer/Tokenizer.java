package dev.speek.tokenizer;

import dev.speek.error.SpeekException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;

public class Tokenizer implements ITokenizer {

    private static final int TAB_WIDTH = 4;

    private static final Map<String, TokenType> KEYWORDS = Map.ofEntries(
            Map.entry("let", TokenType.LET),
            Map.entry("be", TokenType.BE),
            Map.entry("say", TokenType.SAY),
            Map.entry("if", TokenType.IF),
            Map.entry("then", TokenType.THEN),
            Map.entry("else", TokenType.ELSE),
            Map.entry("repeat", TokenType.REPEAT),
            Map.entry("times", TokenType.TIMES),
            Map.entry("while", TokenType.WHILE),
            Map.entry("define", TokenType.DEFINE),
            Map.entry("with", TokenType.WITH),
            Map.entry("call", TokenType.CALL),
            Map.entry("give", TokenType.GIVE),
            Map.entry("back", TokenType.BACK),
            Map.entry("and", TokenType.AND),
            Map.entry("is", TokenType.IS),
            Map.entry("greater", TokenType.GREATER),
            Map.entry("less", TokenType.LESS),
            Map.entry("than", TokenType.THAN),
            Map.entry("at", TokenType.AT),
            Map.entry("least", TokenType.LEAST),
            Map.entry("most", TokenType.MOST),
            Map.entry("equal", TokenType.EQUAL),
            Map.entry("not", TokenType.NOT),
            Map.entry("to", TokenType.TO));

    private final String source;
    private final List<Token> tokens = new ArrayList<>();
    private final List<SpeekException> errors = new ArrayList<>();
    private final Deque<Integer> indents = new ArrayDeque<>();
    private int pos;
    private int line = 1;
    private int lineStart;
    private boolean atLineStart = true;
    private boolean lineHasTokens;

    public Tokenizer(String source) {
        this.source = source;
        indents.push(0);
    }

    @Override
    public List<Token> tokenize() {
        while (pos < source.length()) {
            if (atLineStart) {
                atLineStart = false;
                handleIndentation();
                if (pos >= source.length()) {
                    break;
                }
            }
            scanToken(source.charAt(pos));
        }
        if (lineHasTokens) {
            add(TokenType.NEWLINE, "\n", column());
        }
        while (indents.peek() > 0) {
            indents.pop();
            add(TokenType.DEDENT, "", column());
        }
        add(TokenType.EOF, "", column());
        if (!errors.isEmpty()) {
            throw errors.get(0);
        }
        return tokens;
    }

    @Override
    public List<Token> tokens() {
        return tokens;
    }

    @Override
    public List<SpeekException> errors() {
        return errors;
    }

    private void handleIndentation() {
        int width = 0;
        int p = pos;
        while (p < source.length()) {
            char c = source.charAt(p);
            if (c == ' ') {
                width++;
            } else if (c == '\t') {
                width += TAB_WIDTH - (width % TAB_WIDTH);
            } else if (c != '\r') {
                break;
            }
            p++;
        }
        boolean blank = p >= source.length() || source.charAt(p) == '\n' || source.charAt(p) == '#';
        pos = p;
        if (blank) {
            return;
        }
        int current = indents.peek();
        if (width > current) {
            indents.push(width);
            add(TokenType.INDENT, "", column());
        } else if (width < current) {
            while (indents.peek() > width) {
                indents.pop();
                add(TokenType.DEDENT, "", column());
            }
            if (indents.peek() != width) {
                errors.add(SpeekException.lexical(
                        "Indentation does not match any outer block. Use the same indentation as an earlier line.",
                        line, column()));
            }
        }
    }

    private void scanToken(char c) {
        switch (c) {
            case ' ', '\t', '\r' -> pos++;
            case '\n' -> {
                if (lineHasTokens) {
                    add(TokenType.NEWLINE, "\n", column());
                }
                pos++;
                line++;
                lineStart = pos;
                atLineStart = true;
                lineHasTokens = false;
            }
            case '#' -> {
                while (pos < source.length() && source.charAt(pos) != '\n') {
                    pos++;
                }
            }
            case '"' -> readString();
            case '+' -> single(TokenType.PLUS);
            case '-' -> single(TokenType.MINUS);
            case '*' -> single(TokenType.STAR);
            case '/' -> single(TokenType.SLASH);
            case '(' -> single(TokenType.LPAREN);
            case ')' -> single(TokenType.RPAREN);
            case ',' -> single(TokenType.COMMA);
            case '=' -> {
                if (peek(1) == '=') {
                    pair(TokenType.EQUAL_EQUAL);
                } else {
                    unexpected(c, "Use 'let x be ...' to assign, or '==' to compare.");
                }
            }
            case '!' -> {
                if (peek(1) == '=') {
                    pair(TokenType.BANG_EQUAL);
                } else {
                    unexpected(c, "Did you mean '!='?");
                }
            }
            case '<' -> {
                if (peek(1) == '=') {
                    pair(TokenType.LTE);
                } else {
                    single(TokenType.LT);
                }
            }
            case '>' -> {
                if (peek(1) == '=') {
                    pair(TokenType.GTE);
                } else {
                    single(TokenType.GT);
                }
            }
            default -> {
                if (Character.isDigit(c)) {
                    readNumber();
                } else if (Character.isLetter(c) || c == '_') {
                    readWord();
                } else {
                    unexpected(c, null);
                }
            }
        }
    }

    private void single(TokenType type) {
        add(type, String.valueOf(source.charAt(pos)), column());
        pos++;
    }

    private void pair(TokenType type) {
        add(type, source.substring(pos, pos + 2), column());
        pos += 2;
    }

    private void unexpected(char c, String hint) {
        String message = "Unexpected character '" + c + "'." + (hint == null ? "" : " " + hint);
        errors.add(SpeekException.lexical(message, line, column()));
        pos++;
    }

    private void readWord() {
        int start = pos;
        int col = column();
        while (pos < source.length()
                && (Character.isLetterOrDigit(source.charAt(pos)) || source.charAt(pos) == '_')) {
            pos++;
        }
        String word = source.substring(start, pos);
        add(KEYWORDS.getOrDefault(word.toLowerCase(), TokenType.IDENTIFIER), word, col);
    }

    private void readNumber() {
        int start = pos;
        int col = column();
        while (pos < source.length() && Character.isDigit(source.charAt(pos))) {
            pos++;
        }
        if (peek(0) == '.' && Character.isDigit(peek(1))) {
            pos++;
            while (pos < source.length() && Character.isDigit(source.charAt(pos))) {
                pos++;
            }
        }
        add(TokenType.NUMBER, source.substring(start, pos), col);
    }

    private void readString() {
        int col = column();
        pos++;
        StringBuilder text = new StringBuilder();
        while (pos < source.length() && source.charAt(pos) != '"' && source.charAt(pos) != '\n') {
            char c = source.charAt(pos);
            if (c == '\\' && pos + 1 < source.length()) {
                char next = source.charAt(pos + 1);
                switch (next) {
                    case 'n' -> text.append('\n');
                    case 't' -> text.append('\t');
                    case '"' -> text.append('"');
                    case '\\' -> text.append('\\');
                    default -> text.append(c).append(next);
                }
                pos += 2;
            } else {
                text.append(c);
                pos++;
            }
        }
        if (pos >= source.length() || source.charAt(pos) == '\n') {
            errors.add(SpeekException.lexical("Unterminated string. Add a closing \" before the end of the line.",
                    line, col));
            return;
        }
        pos++;
        add(TokenType.STRING, text.toString(), col);
    }

    private char peek(int offset) {
        int index = pos + offset;
        return index < source.length() ? source.charAt(index) : '\0';
    }

    private int column() {
        return pos - lineStart + 1;
    }

    private void add(TokenType type, String value, int col) {
        tokens.add(new Token(type, value, line, col));
        if (type != TokenType.INDENT && type != TokenType.DEDENT && type != TokenType.NEWLINE
                && type != TokenType.EOF) {
            lineHasTokens = true;
        }
    }
}
