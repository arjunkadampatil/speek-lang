package dev.speek.interpreter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.speek.ast.AstView;
import dev.speek.error.ErrorFormatter;
import dev.speek.error.SpeekException;
import org.junit.jupiter.api.Test;

class AstViewTest {

    @Test
    void viewCarriesTypeLabelAndPosition() {
        AstView program = AstView.program(new Interpreter().analyze("let x be 7").program());
        AstView let = program.children().get(0);
        assertEquals("Let", let.type());
        assertEquals("x", let.label());
        assertEquals(1, let.line());
        assertEquals("Number", let.children().get(0).type());
        assertEquals("7", let.children().get(0).label());
    }

    @Test
    void formatterHandlesPositionsOutsideTheSource() {
        SpeekException e = SpeekException.runtime("boom", 99, 1);
        assertEquals(e.getMessage(), ErrorFormatter.format(e, "say 1"));
    }

    @Test
    void formatterPointsAtTheColumn() {
        SpeekException e = SpeekException.syntax("bad", 1, 3);
        assertTrue(ErrorFormatter.format(e, "ab cd").endsWith("  ^"));
    }
}
