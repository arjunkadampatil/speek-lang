package parser;

import ast.*;
import instructions.*;
import tokenizer.Token;
import tokenizer.TokenType;

import java.util.ArrayList;
import java.util.List;

/**
 * Parser — Converts the flat list of Tokens into a list of Instructions.
 */
public class Parser implements IParser {

    private final List<Token> tokens; // the flat list from the Tokenizer
    private int pos;                  // which token we are currently looking at

    /**
     * Create a Parser for the given token list.
     *
     * @param tokens the token list produced by the Tokenizer
     */
    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.pos = 0;
    }

    // ─────────────────────────────────────────────────────────────────────
    // Public entry point
    // ─────────────────────────────────────────────────────────────────────

    /**
     * Parse all tokens and return the list of top-level Instructions.
     *
     * @return the parsed program as a list of instructions
     */
    public List<Instruction> parse() {
        List<Instruction> instructions = new ArrayList<>();

        while (!isAtEnd()) {
            // Skip blank lines (consecutive newlines)
            if (check(TokenType.NEWLINE)) {
                advance();
                continue;
            }
            // Parse one instruction and add it to the list
            Instruction instruction = parseInstruction();
            if (instruction != null) {
                instructions.add(instruction);
            }
        }

        return instructions;
    }

    // ─────────────────────────────────────────────────────────────────────
    // Instruction parsing
    // ─────────────────────────────────────────────────────────────────────

    /**
     * Decide which kind of instruction starts at the current token and
     * delegate to the appropriate parse method.
     */
    private Instruction parseInstruction() {
        Token current = peek();

        if (current.getType() == TokenType.LET) {
            return parseAssign();
        } else if (current.getType() == TokenType.SAY) {
            return parsePrint();
        } else if (current.getType() == TokenType.IF) {
            return parseIf();
        } else if (current.getType() == TokenType.REPEAT) {
            return parseRepeat();
        }

        // Unknown token at the start of a line — skip the line and warn
        System.err.println("[Parser] Warning: unexpected token '"
                + current.getValue() + "' on line " + current.getLine()
                + " — skipping line.");
        skipLine();
        return null;
    }

    /**
     * Parse:  let <identifier> be <expression>
     */
    private Instruction parseAssign() {
        int line = peek().getLine();
        consume(TokenType.LET, "Expected 'let'");                       // let
        Token nameToken = consume(TokenType.IDENTIFIER,
                "Expected variable name after 'let' on line " + line); // x
        consume(TokenType.BE, "Expected 'be' after variable name '"
                + nameToken.getValue() + "' on line " + line);         // be
        Expression value = parseExpression();                           // <expr>
        consumeNewlineOrEOF();
        return new AssignInstruction(nameToken.getValue(), value);
    }

    /**
     * Parse:  say <expression>
     */
    private Instruction parsePrint() {
        int line = peek().getLine();
        consume(TokenType.SAY, "Expected 'say'");   // say
        Expression expr = parseExpression();        // <expr>
        consumeNewlineOrEOF();
        return new PrintInstruction(expr);
    }
}
