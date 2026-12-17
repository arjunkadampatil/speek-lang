package dev.speek.error;

public final class ErrorFormatter {

    private ErrorFormatter() {
    }

    public static String format(SpeekException error, String source) {
        StringBuilder out = new StringBuilder(error.getMessage());
        String[] lines = source.split("\r?\n", -1);
        int index = error.line() - 1;
        if (index < 0 || index >= lines.length) {
            return out.toString();
        }
        String number = String.valueOf(error.line());
        String gutter = " ".repeat(number.length());
        out.append(System.lineSeparator()).append("  ").append(number).append(" | ").append(lines[index]);
        out.append(System.lineSeparator()).append("  ").append(gutter).append(" | ")
                .append(" ".repeat(Math.max(0, error.column() - 1))).append('^');
        return out.toString();
    }
}
