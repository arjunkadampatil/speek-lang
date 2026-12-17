package dev.speek.api;

import dev.speek.runtime.Limits;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "speek.sandbox")
public record SandboxProperties(
        long timeoutMillis,
        long maxLoopIterations,
        int maxOutputChars,
        int maxStringLength,
        int maxCallDepth,
        int maxCodeChars,
        int maxRequestBytes,
        int workers,
        int queueSize,
        int requestsPerMinute) {

    public Limits limits() {
        return new Limits(maxLoopIterations, maxOutputChars, maxStringLength, maxCallDepth, timeoutMillis);
    }
}
