package dev.speek.tokenizer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.speek.error.SpeekException;
import java.util.List;
import org.junit.jupiter.api.Test;

class TokenizerTest {

    private static List<TokenType> types(String source) {
        return new Tokenizer(source).tokenize().stream().map(Token::type).toList();
    }

    @Test
    void tokenizesAssignment() {
        assertEquals(List.of(TokenType.LET, TokenType.IDENTIFIER, TokenType.BE, TokenType.NUMBER,
                TokenType.NEWLINE, TokenType.EOF), types("let x be 10"));
    }

    @Test
    void keywordsAreCaseInsensitive() {
        assertEquals(TokenType.LET, new Tokenizer("LET").tokenize().get(0).type());
    }

    @Test
    void tracksLineAndColumnStartingAtOne() {
        List<Token> tokens = new Tokenizer("let x be 1\nsay x").tokenize();
        Token say = tokens.stream().filter(t -> t.type() == TokenType.SAY).findFirst().orElseThrow();
        assertEquals(2, say.line());
        assertEquals(1, say.column());
        Token x = tokens.get(1);
        assertEquals(1, x.line());
        assertEquals(5, x.column());
    }

    @Test
    void readsDecimalNumbers() {
        assertEquals("3.14", new Tokenizer("3.14").tokenize().get(0).value());
    }

    @Test
    void numberFollowedByDotWithoutDigitsStaysAnInteger() {
        assertThrows(SpeekException.class, () -> new Tokenizer("1.").tokenize());
    }

    @Test
    void readsStringsWithEscapes() {
        Token t = new Tokenizer("\"a\\\"b\\n\\t\\\\c\\q\"").tokenize().get(0);
        assertEquals(TokenType.STRING, t.type());
        assertEquals("a\"b\n\t\\c\\q", t.value());
    }

    @Test
    void skipsCommentsAndBlankLines() {
        assertEquals(List.of(TokenType.SAY, TokenType.NUMBER, TokenType.NEWLINE, TokenType.EOF),
                types("# note\n\n   # indented note\nsay 1 # trailing\n\n"));
    }

    @Test
    void operatorsAndPunctuation() {
        assertEquals(List.of(TokenType.PLUS, TokenType.MINUS, TokenType.STAR, TokenType.SLASH,
                TokenType.EQUAL_EQUAL, TokenType.BANG_EQUAL, TokenType.LT, TokenType.GT, TokenType.LTE,
                TokenType.GTE, TokenType.LPAREN, TokenType.RPAREN, TokenType.COMMA, TokenType.NEWLINE,
                TokenType.EOF), types("+ - * / == != < > <= >= ( ) ,"));
    }

    @Test
    void wordOperatorsAreKeywords() {
        assertEquals(List.of(TokenType.IS, TokenType.AT, TokenType.LEAST, TokenType.IS, TokenType.NOT,
                TokenType.EQUAL, TokenType.TO, TokenType.NEWLINE, TokenType.EOF),
                types("is at least is not equal to"));
    }

    @Test
    void emitsIndentAndDedent() {
        assertEquals(List.of(TokenType.WHILE, TokenType.IDENTIFIER, TokenType.NEWLINE, TokenType.INDENT,
                TokenType.SAY, TokenType.NUMBER, TokenType.NEWLINE, TokenType.DEDENT, TokenType.SAY,
                TokenType.NUMBER, TokenType.NEWLINE, TokenType.EOF), types("while x\n    say 1\nsay 2"));
    }

    @Test
    void closesNestedBlocksAtEndOfFile() {
        List<TokenType> types = types("a\n  b\n    c");
        assertEquals(2, types.stream().filter(t -> t == TokenType.DEDENT).count());
        assertEquals(TokenType.EOF, types.get(types.size() - 1));
    }

    @Test
    void tabsCountAsIndentation() {
        assertTrue(types("a\n\tb").contains(TokenType.INDENT));
    }

    @Test
    void identifiersMayContainUnderscoresAndDigits() {
        Token t = new Tokenizer("_my_var2").tokenize().get(0);
        assertEquals(TokenType.IDENTIFIER, t.type());
        assertEquals("_my_var2", t.value());
    }

    @Test
    void reportsUnexpectedCharacterWithPosition() {
        SpeekException e = assertThrows(SpeekException.class, () -> new Tokenizer("say 1\nsay @").tokenize());
        assertEquals(SpeekException.Kind.LEXICAL, e.kind());
        assertEquals(2, e.line());
        assertEquals(5, e.column());
    }

    @Test
    void reportsLoneEqualsAndBang() {
        assertThrows(SpeekException.class, () -> new Tokenizer("x = 1").tokenize());
        assertThrows(SpeekException.class, () -> new Tokenizer("x ! 1").tokenize());
    }

    @Test
    void reportsUnterminatedString() {
        Tokenizer tokenizer = new Tokenizer("say \"oops\nsay 1");
        SpeekException e = assertThrows(SpeekException.class, tokenizer::tokenize);
        assertEquals(1, e.line());
        assertEquals(5, e.column());
        assertTrue(e.getMessage().contains("Unterminated"));
    }

    @Test
    void reportsUnterminatedStringAtEndOfFile() {
        assertThrows(SpeekException.class, () -> new Tokenizer("say \"oops").tokenize());
    }

    @Test
    void reportsBadDedent() {
        SpeekException e = assertThrows(SpeekException.class,
                () -> new Tokenizer("if x then\n        say 1\n    say 2").tokenize());
        assertEquals(3, e.line());
    }

    @Test
    void collectsEveryLexicalErrorAndKeepsTokens() {
        Tokenizer tokenizer = new Tokenizer("say @\nsay #x\nsay $");
        assertThrows(SpeekException.class, tokenizer::tokenize);
        assertEquals(2, tokenizer.errors().size());
        assertTrue(tokenizer.tokens().size() > 3);
    }

    @Test
    void windowsLineEndingsAreAccepted() {
        assertEquals(List.of(TokenType.SAY, TokenType.NUMBER, TokenType.NEWLINE, TokenType.SAY, TokenType.NUMBER,
                TokenType.NEWLINE, TokenType.EOF), types("say 1\r\nsay 2\r\n"));
    }
}
