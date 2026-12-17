package dev.speek.tokenizer;

public record Token(TokenType type, String value, int line, int column) {
}
