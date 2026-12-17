package dev.speek.error;

public class SpeekException extends RuntimeException {

    public enum Kind {
        LEXICAL("Lexical error"),
        SYNTAX("Syntax error"),
        RUNTIME("Runtime error"),
        LIMIT("Limit exceeded");

        private final String label;

        Kind(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    private final Kind kind;
    private final String detail;
    private final int line;
    private final int column;

    public SpeekException(Kind kind, String detail, int line, int column) {
        super(kind.label() + " at line " + line + ", column " + column + ": " + detail, null, false, false);
        this.kind = kind;
        this.detail = detail;
        this.line = line;
        this.column = column;
    }

    public static SpeekException lexical(String detail, int line, int column) {
        return new SpeekException(Kind.LEXICAL, detail, line, column);
    }

    public static SpeekException syntax(String detail, int line, int column) {
        return new SpeekException(Kind.SYNTAX, detail, line, column);
    }

    public static SpeekException runtime(String detail, int line, int column) {
        return new SpeekException(Kind.RUNTIME, detail, line, column);
    }

    public static SpeekException limit(String detail, int line, int column) {
        return new SpeekException(Kind.LIMIT, detail, line, column);
    }

    public Kind kind() {
        return kind;
    }

    public String detail() {
        return detail;
    }

    public int line() {
        return line;
    }

    public int column() {
        return column;
    }
}
