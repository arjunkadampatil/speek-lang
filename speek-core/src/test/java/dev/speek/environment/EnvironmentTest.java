package dev.speek.environment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

class EnvironmentTest {

    @Test
    void storesAndReadsValues() {
        Environment<Object> env = new Environment<>();
        env.set("x", 1.0);
        assertEquals(1.0, env.get("x"));
        assertTrue(env.contains("x"));
        assertFalse(env.contains("y"));
    }

    @Test
    void missingVariableThrows() {
        assertThrows(NoSuchElementException.class, () -> new Environment<String>().get("nope"));
    }

    @Test
    void childSeesAndUpdatesParentVariables() {
        Environment<Integer> parent = new Environment<>();
        parent.set("a", 1);
        Environment<Integer> child = new Environment<>(parent);
        assertEquals(1, child.get("a"));
        child.set("a", 2);
        assertEquals(2, parent.get("a"));
    }

    @Test
    void newVariablesStayLocalAndDeclareShadows() {
        Environment<Integer> parent = new Environment<>();
        parent.set("a", 1);
        Environment<Integer> child = new Environment<>(parent);
        child.set("b", 5);
        child.declare("a", 9);
        assertFalse(parent.contains("b"));
        assertEquals(9, child.get("a"));
        assertEquals(1, parent.get("a"));
        assertTrue(child.toString().startsWith("Environment"));
    }
}
