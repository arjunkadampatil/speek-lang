package dev.speek.runtime;

public record Limits(long maxLoopIterations, int maxOutputChars, int maxStringLength,
                     int maxCallDepth, long timeoutMillis) {

    public static Limits unlimited() {
        return new Limits(Long.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, 200, 0);
    }

    public static Limits sandbox() {
        return new Limits(100_000, 10_000, 10_000, 100, 2_000);
    }
}
