package dev.speek.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.speek.ast.AstView;
import dev.speek.error.SpeekException;
import dev.speek.tokenizer.Tokenizer;
import org.junit.jupiter.api.Test;

class ParserTest {

    private static String tree(String source) {
        return AstView.program(new Parser(new Tokenizer(source).tokenize()).parse()).render();
    }

    private static Parser parserFor(String source) {
        return new Parser(new Tokenizer(source).tokenize());
    }

    private static SpeekException syntaxError(String source) {
        return assertThrows(SpeekException.class, () -> parserFor(source).parse());
    }

    @Test
    void multiplicationBindsTighterThanAddition() {
        assertEquals("Program\n`- Let x\n   `- BinaryOp +\n      |- Number 1\n      `- BinaryOp *\n"
                + "         |- Number 2\n         `- Number 3\n", tree("let x be 1 + 2 * 3"));
    }

    @Test
    void subtractionIsLeftAssociative() {
        assertEquals("Program\n`- Say\n   `- BinaryOp -\n      |- BinaryOp -\n      |  |- Number 10\n"
                + "      |  `- Number 4\n      `- Number 3\n", tree("say 10 - 4 - 3"));
    }

    @Test
    void bracketsOverridePrecedence() {
        assertEquals("Program\n`- Say\n   `- BinaryOp *\n      |- BinaryOp +\n      |  |- Number 1\n"
                + "      |  `- Number 2\n      `- Number 3\n", tree("say (1 + 2) * 3"));
    }

    @Test
    void unaryMinusBindsTightest() {
        assertTrue(tree("say -2 * 3").contains("BinaryOp *\n      |- Negate -"));
    }

    @Test
    void comparisonHasLowestPrecedence() {
        assertTrue(tree("say 1 + 1 == 2").contains("BinaryOp ==\n      |- BinaryOp +"));
    }

    @Test
    void parsesEveryComparisonForm() {
        for (String form : new String[] {"is greater than", "is less than", "is at least", "is at most",
                "is equal to", "is not equal to", "==", "!=", "<", ">", "<=", ">="}) {
            assertTrue(tree("if 1 " + form + " 2 then\n    say 1").contains("If"), form);
        }
    }

    @Test
    void parsesElseAndElseIf() {
        String t = tree("if 1 < 2 then\n    say 1\nelse if 2 < 3 then\n    say 2\nelse\n    say 3");
        assertTrue(t.contains("Block then"));
        assertTrue(t.contains("Block else"));
        assertEquals(2, t.split("If", -1).length - 1, "outer and nested if are present");
    }

    @Test
    void parsesNestedBlocks() {
        String t = tree("while 1 < 2\n    if 1 < 2 then\n        say 1\n    say 2\nsay 3");
        assertTrue(t.contains("While"));
        assertTrue(t.contains("Block then"));
    }

    @Test
    void parsesFunctionDefinitionAndCalls() {
        String t = tree("define add with a and b\n    give back a + b\nlet r be call add with 1, 2\ncall add with 3 and 4");
        assertTrue(t.contains("Define add(a, b)"));
        assertTrue(t.contains("GiveBack"));
        assertTrue(t.contains("Call add"));
        assertTrue(t.contains("CallStatement"));
    }

    @Test
    void parsesFunctionWithoutParameters() {
        assertTrue(tree("define hi\n    say 1\ncall hi").contains("Define hi()"));
    }

    @Test
    void blankLinesInsideBlocksAreFine() {
        assertTrue(tree("repeat 2 times\n    say 1\n\n    say 2").contains("Repeat"));
    }

    @Test
    void reportsMissingBe() {
        SpeekException e = syntaxError("let x 10");
        assertEquals(SpeekException.Kind.SYNTAX, e.kind());
        assertEquals(1, e.line());
        assertEquals(7, e.column());
        assertTrue(e.detail().contains("'be'"));
    }

    @Test
    void reportsMissingThen() {
        assertTrue(syntaxError("if 1 < 2\n    say 1").detail().contains("'then'"));
    }

    @Test
    void reportsMissingTimes() {
        assertTrue(syntaxError("repeat 3\n    say 1").detail().contains("'times'"));
    }

    @Test
    void reportsMissingBlock() {
        SpeekException e = syntaxError("while 1 < 2\nsay 1");
        assertEquals(2, e.line());
        assertTrue(e.detail().contains("indented block"));
    }

    @Test
    void reportsUnexpectedIndentation() {
        assertTrue(syntaxError("say 1\n    say 2").detail().contains("indentation"));
    }

    @Test
    void reportsUnknownStatement() {
        assertTrue(syntaxError("hello world").detail().contains("A line should start with"));
    }

    @Test
    void reportsTrailingTokens() {
        assertTrue(syntaxError("say 1 2").detail().contains("own line"));
    }

    @Test
    void reportsBadOperandsAndBrackets() {
        assertTrue(syntaxError("say +").detail().contains("Expected a number"));
        assertTrue(syntaxError("say (1 + 2").detail().contains("')'"));
        assertTrue(syntaxError("say 1 +").detail().contains("end of the line"));
    }

    @Test
    void reportsIncompleteComparisonWords() {
        assertTrue(syntaxError("if 1 is 2 then\n    say 1").detail().contains("after 'is'"));
        assertThrows(SpeekException.class, () -> parserFor("if 1 is greater 2 then\n    say 1").parse());
        assertThrows(SpeekException.class, () -> parserFor("if 1 is less 2 then\n    say 1").parse());
        assertThrows(SpeekException.class, () -> parserFor("if 1 is at 2 then\n    say 1").parse());
        assertThrows(SpeekException.class, () -> parserFor("if 1 is equal 2 then\n    say 1").parse());
        assertThrows(SpeekException.class, () -> parserFor("if 1 is not 2 then\n    say 1").parse());
        assertThrows(SpeekException.class, () -> parserFor("if 1 is not equal 2 then\n    say 1").parse());
    }

    @Test
    void reportsGiveBackOutsideFunction() {
        assertTrue(syntaxError("give back 1").detail().contains("inside a function"));
        assertThrows(SpeekException.class, () -> parserFor("give 1").parse());
    }

    @Test
    void reportsDuplicateParameter() {
        assertTrue(syntaxError("define f with a and a\n    say a").detail().contains("twice"));
    }

    @Test
    void reportsMissingNames() {
        assertThrows(SpeekException.class, () -> parserFor("let be 1").parse());
        assertThrows(SpeekException.class, () -> parserFor("define\n    say 1").parse());
        assertThrows(SpeekException.class, () -> parserFor("say call").parse());
        assertThrows(SpeekException.class, () -> parserFor("define f with\n    say 1").parse());
    }

    @Test
    void collectsSeveralErrorsAndRecovers() {
        Parser parser = parserFor("let x\nsay 1\nlet y\nif 1 < 2\n    say bad bad\nsay 2\nlet z");
        assertThrows(SpeekException.class, parser::parse);
        assertEquals(4, parser.errors().size());
        assertEquals(1, parser.errors().get(0).line());
        assertEquals(3, parser.errors().get(1).line());
    }

    @Test
    void errorInsideBlockDoesNotHideLaterErrors() {
        Parser parser = parserFor("while 1 < 2\n    let a\n    let b\nlet c");
        assertThrows(SpeekException.class, parser::parse);
        assertEquals(3, parser.errors().size());
    }

    @Test
    void stopsAtErrorLimit() {
        Parser parser = parserFor("let\n".repeat(100));
        assertThrows(SpeekException.class, parser::parse);
        assertEquals(20, parser.errors().size());
    }

    @Test
    void rejectsDeeplyNestedExpressions() {
        String source = "say " + "(".repeat(200) + "1" + ")".repeat(200);
        assertTrue(syntaxError(source).detail().contains("nested too deeply"));
    }

    @Test
    void rejectsDeeplyNestedBlocks() {
        StringBuilder source = new StringBuilder();
        for (int i = 0; i < 120; i++) {
            source.append("    ".repeat(i)).append("while 1 < 2\n");
        }
        source.append("    ".repeat(120)).append("say 1\n");
        assertTrue(syntaxError(source.toString()).detail().contains("nested too deeply"));
    }

    @Test
    void emptyProgramIsValid() {
        assertEquals("Program\n", tree("# nothing here\n\n"));
    }
}
