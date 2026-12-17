package dev.speek.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainTest {

    @TempDir
    Path dir;

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    private int run(String... args) {
        return Main.run(args, new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
    }

    private String file(String source) throws IOException {
        Path path = dir.resolve("p.speek");
        Files.writeString(path, source);
        return path.toString();
    }

    @Test
    void runsAProgram() throws IOException {
        assertEquals(0, run(file("say 1 + 1")));
        assertEquals("2", out.toString().trim());
    }

    @Test
    void printsTokens() throws IOException {
        assertEquals(0, run("--tokens", file("say 1")));
        assertTrue(out.toString().contains("SAY"));
        assertTrue(out.toString().contains("NUMBER"));
    }

    @Test
    void printsAstWithoutRunning() throws IOException {
        assertEquals(0, run("--ast", file("while 1 < 2\n    say 1")));
        assertTrue(out.toString().startsWith("Program"));
        assertTrue(out.toString().contains("While"));
    }

    @Test
    void bothFlagsTogether() throws IOException {
        assertEquals(0, run("--tokens", "--ast", file("say 1")));
        assertTrue(out.toString().contains("LINE"));
        assertTrue(out.toString().contains("Program"));
    }

    @Test
    void errorsAreShownWithASourceExcerpt() throws IOException {
        assertEquals(1, run(file("say 1\nsay oops")));
        assertTrue(err.toString().contains("line 2, column 5"));
        assertTrue(err.toString().contains("say oops"));
        assertTrue(err.toString().contains("^"));
    }

    @Test
    void syntaxErrorsStillPrintTokensForTheTokensFlag() throws IOException {
        assertEquals(1, run("--tokens", "--ast", file("let")));
        assertTrue(out.toString().contains("LET"));
        assertTrue(err.toString().contains("Syntax error"));
    }

    @Test
    void helpAndUsage() {
        assertEquals(0, run("--help"));
        assertTrue(out.toString().contains("Usage"));
        assertEquals(2, run());
        assertEquals(2, run("--bogus", "x"));
        assertEquals(2, run("a.speek", "b.speek"));
    }

    @Test
    void missingFile() {
        assertEquals(2, run(dir.resolve("missing.speek").toString()));
        assertTrue(err.toString().contains("Could not read"));
    }
}
