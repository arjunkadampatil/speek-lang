package dev.speek.api;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record RunRequest(
        @NotNull(message = "code is required")
        @Schema(description = "SPEEK source code", example = "let x be 10\nsay x * 2")
        String code) {
}
