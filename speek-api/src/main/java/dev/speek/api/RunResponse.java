package dev.speek.api;

import dev.speek.ast.AstView;
import dev.speek.error.SpeekException;
import dev.speek.tokenizer.Token;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record RunResponse(
        @Schema(description = "Everything the program printed, one line per 'say'") String output,
        @Schema(description = "Tokens produced by the tokenizer") List<TokenView> tokens,
        @Schema(description = "Syntax tree, or null when the program did not parse") AstView ast,
        @Schema(description = "Lexical, syntax, runtime or limit errors") List<ErrorView> errors,
        @Schema(description = "Wall-clock time spent running, in milliseconds") long timeMs) {

    public record TokenView(String type, String value, int line, int column) {
        static TokenView of(Token token) {
            return new TokenView(token.type().name(), token.value(), token.line(), token.column());
        }
    }

    public record ErrorView(String kind, String message, int line, int column) {
        static ErrorView of(SpeekException e) {
            return new ErrorView(e.kind().name(), e.getMessage(), e.line(), e.column());
        }

        static ErrorView limit(String message) {
            return new ErrorView(SpeekException.Kind.LIMIT.name(), message, 1, 1);
        }
    }
}
