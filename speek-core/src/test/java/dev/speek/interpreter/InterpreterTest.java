package dev.speek.interpreter;

import static dev.speek.TestSupport.fail;
import static dev.speek.TestSupport.run;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.speek.error.SpeekException;
import dev.speek.runtime.ExecutionContext;
import dev.speek.runtime.Limits;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class InterpreterTest {

    @Test
    void sayPrintsNumbersWithoutTrailingZero() {
        assertEquals(List.of("16", "2.5", "-3"), run("say 16\nsay 5 / 2\nsay -3"));
    }

    @Test
    void sayPrintsStrings() {
        assertEquals(List.of("hi there"), run("say \"hi there\""));
    }

    @Test
    void letStoresAndOverwritesVariables() {
        assertEquals(List.of("10", "11"), run("let x be 10\nsay x\nlet x be x + 1\nsay x"));
    }

    @Test
    void operatorPrecedence() {
        assertEquals(List.of("16", "26", "7", "5", "8"),
                run("say 10 + 3 * 2\nsay (10 + 3) * 2\nsay 10 - 6 / 2\nsay 10 - 3 - 2\nsay 2 * 2 * 2"));
    }

    @Test
    void unaryMinus() {
        assertEquals(List.of("-4", "4"), run("say -2 * 2\nsay - -4"));
    }

    @Test
    void divisionProducesDecimals() {
        assertEquals(List.of("0.1", "3.3333333333333335"), run("say 1 / 10\nsay 10 / 3"));
    }

    @Test
    void largeNumbersPrintWithoutExponent() {
        assertEquals(List.of("1000000000000000000000"), run("say 10 * 100000000000000000000"));
    }

    @Test
    void stringConcatenationFormatsNumbers() {
        assertEquals(List.of("Total: 5", "5 items", "a1b", "x true"),
                run("say \"Total: \" + 5\nsay 5 + \" items\"\nsay \"a\" + 1 + \"b\"\nsay \"x \" + (1 == 1)"));
    }

    @Test
    void comparisonsReturnBooleans() {
        assertEquals(List.of("true", "false", "true", "true", "false", "true"),
                run("say 3 > 2\nsay 3 < 2\nsay 3 >= 3\nsay 2 <= 3\nsay 1 == 2\nsay 1 != 2"));
    }

    @Test
    void equalityWorksForStringsAndMixedTypes() {
        assertEquals(List.of("true", "false", "false"),
                run("say \"a\" == \"a\"\nsay \"a\" == \"b\"\nsay 1 == \"1\""));
    }

    @Test
    void ifTakesThenBranch() {
        assertEquals(List.of("Pass"), run("let s be 85\nif s is greater than 50 then\n    say \"Pass\""));
    }

    @Test
    void ifSkipsBodyWhenFalse() {
        assertEquals(List.of(), run("if 1 is greater than 2 then\n    say \"no\""));
    }

    @Test
    void ifElse() {
        assertEquals(List.of("Fail"),
                run("let s be 40\nif s is greater than 50 then\n    say \"Pass\"\nelse\n    say \"Fail\""));
    }

    @Test
    void elseIfChain() {
        String program = "define f with n\n    if n is less than 0 then\n        give back \"neg\"\n"
                + "    else if n == 0 then\n        give back \"zero\"\n    else\n        give back \"pos\"\n"
                + "say call f with -1\nsay call f with 0\nsay call f with 9";
        assertEquals(List.of("neg", "zero", "pos"), run(program));
    }

    @Test
    void wordComparisons() {
        assertEquals(List.of("a", "b", "c", "d", "e"),
                run("if 5 is at least 5 then\n    say \"a\"\nif 5 is at most 5 then\n    say \"b\"\n"
                        + "if 5 is equal to 5 then\n    say \"c\"\nif 5 is not equal to 4 then\n    say \"d\"\n"
                        + "if 4 is less than 5 then\n    say \"e\""));
    }

    @Test
    void repeatRunsBodyNTimes() {
        assertEquals(List.of("1", "2", "3", "4"), run("let i be 1\nrepeat 4 times\n    say i\n    let i be i + 1"));
    }

    @Test
    void repeatZeroTimesSkipsBody() {
        assertEquals(List.of(), run("repeat 0 times\n    say 1"));
    }

    @Test
    void repeatAcceptsAnExpression() {
        assertEquals(List.of("x", "x", "x"), run("let n be 1\nrepeat n + 2 times\n    say \"x\""));
    }

    @Test
    void whileLoopCountsDown() {
        assertEquals(List.of("3", "2", "1"), run("let n be 3\nwhile n is greater than 0\n    say n\n    let n be n - 1"));
    }

    @Test
    void whileNeverRunsWhenFalseAtStart() {
        assertEquals(List.of(), run("while 1 > 2\n    say 1"));
    }

    @Test
    void nestedLoopsAndConditions() {
        String program = "let i be 1\nwhile i is at most 3\n    let j be 1\n    while j is at most 2\n"
                + "        if i == 2 then\n            say i * 10 + j\n        j_done\n";
        assertEquals(SpeekException.Kind.SYNTAX, fail(program).kind());
        String valid = "let i be 1\nwhile i is at most 3\n    let j be 1\n    while j is at most 2\n"
                + "        if i == 2 then\n            say i * 10 + j\n        let j be j + 1\n    let i be i + 1";
        assertEquals(List.of("21", "22"), run(valid));
    }

    @Test
    void functionsTakeArgumentsAndReturnValues() {
        assertEquals(List.of("5", "Hi Ann"), run("define add with a and b\n    give back a + b\n"
                + "define greet with name\n    give back \"Hi \" + name\nsay call add with 2 and 3\n"
                + "say call greet with \"Ann\""));
    }

    @Test
    void callStatementRunsFunctionForItsEffects() {
        assertEquals(List.of("hello", "hello"),
                run("define hi\n    say \"hello\"\ncall hi\ncall hi"));
    }

    @Test
    void functionWithoutGiveBackYieldsNothing() {
        assertEquals(List.of("nothing"), run("define f\n    let x be 1\nsay call f"));
    }

    @Test
    void giveBackStopsTheFunctionEvenInsideLoops() {
        assertEquals(List.of("3"), run("define find\n    let i be 0\n    while 1 < 2\n        let i be i + 1\n"
                + "        if i == 3 then\n            give back i\nsay call find"));
    }

    @Test
    void recursionWorks() {
        assertEquals(List.of("120"), run("define fact with n\n    if n <= 1 then\n        give back 1\n"
                + "    give back n * call fact with n - 1\nsay call fact with 5"));
    }

    @Test
    void parametersShadowGlobalsAndDoNotLeak() {
        assertEquals(List.of("2", "1"), run("let n be 1\ndefine f with n\n    give back n\nsay call f with 2\nsay n"));
        assertEquals(SpeekException.Kind.RUNTIME,
                fail("define f with n\n    say n\ncall f with 1\nsay n").kind());
    }

    @Test
    void functionsReadAndUpdateGlobals() {
        assertEquals(List.of("2"), run("let total be 1\ndefine bump\n    let total be total + 1\ncall bump\nsay total"));
    }

    @Test
    void callsAsArgumentsNeedBrackets() {
        assertEquals(List.of("10"), run("define mul with a and b\n    give back a * b\n"
                + "define add with a and b\n    give back a + b\nsay call add with (call mul with 2 and 3) and 4"));
    }

    @Test
    void undefinedVariableIsAnErrorWithPosition() {
        SpeekException e = fail("let x be 1\nsay y");
        assertEquals(SpeekException.Kind.RUNTIME, e.kind());
        assertEquals(2, e.line());
        assertEquals(5, e.column());
        assertTrue(e.getMessage().contains("'y'"));
    }

    @Test
    void divisionByZero() {
        assertTrue(fail("say 1 / 0").detail().contains("divide by zero"));
        assertTrue(fail("let z be 0\nsay 5 / z").detail().contains("divide by zero"));
    }

    @Test
    void typeErrors() {
        assertTrue(fail("say \"a\" - 1").detail().contains("Expected a number"));
        assertTrue(fail("say \"a\" > 1").detail().contains("Expected a number"));
        assertTrue(fail("say -\"a\"").detail().contains("negated"));
        assertTrue(fail("if 1 + 1 then\n    say 1").detail().contains("true/false"));
        assertTrue(fail("while 5\n    say 1").detail().contains("true/false"));
        assertTrue(fail("repeat \"a\" times\n    say 1").detail().contains("whole number"));
        assertTrue(fail("repeat -1 times\n    say 1").detail().contains("whole number"));
        assertTrue(fail("repeat 1.5 times\n    say 1").detail().contains("whole number"));
        assertTrue(fail("define f\n    say 1\nsay call f - 1").detail().contains("nothing"));
    }

    @Test
    void functionErrors() {
        assertTrue(fail("call nothere").detail().contains("no function called 'nothere'"));
        assertTrue(fail("define f with a\n    say a\ncall f").detail().contains("needs 1 value but got 0"));
        assertTrue(fail("define f with a\n    say a\ncall f with 1 and 2").detail().contains("got 2 values"));
        assertEquals(3, fail("define f\n    say 1\nsay 1\ncall g").line() - 1);
    }

    @Test
    void runtimeErrorKeepsEarlierOutput() {
        List<String> out = new ArrayList<>();
        RunResult result = new Interpreter().run("say 1\nsay 2\nsay nope\nsay 4",
                new ExecutionContext(out::add, Limits.unlimited()));
        assertFalse(result.ok());
        assertEquals(List.of("1", "2"), out);
        assertEquals(3, result.errors().get(0).line());
        assertEquals(4, result.program().size());
    }

    @Test
    void lexicalAndSyntaxErrorsStopBeforeRunning() {
        List<String> out = new ArrayList<>();
        RunResult lexical = new Interpreter().run("say 1\nsay @", new ExecutionContext(out::add, Limits.unlimited()));
        assertEquals(SpeekException.Kind.LEXICAL, lexical.errors().get(0).kind());
        assertFalse(lexical.tokens().isEmpty());
        RunResult syntax = new Interpreter().run("say 1\nlet", new ExecutionContext(out::add, Limits.unlimited()));
        assertEquals(SpeekException.Kind.SYNTAX, syntax.errors().get(0).kind());
        assertTrue(syntax.program().isEmpty());
        assertTrue(out.isEmpty());
    }

    @Test
    void analyzeDoesNotRunTheProgram() {
        RunResult result = new Interpreter().analyze("while 1 < 2\n    say 1");
        assertTrue(result.ok());
        assertEquals(1, result.program().size());
    }

    @Test
    void defaultRunPrintsToStandardOutput() {
        assertTrue(new Interpreter().run("let x be 1").ok());
    }

    @Test
    void loopIterationLimit() {
        Limits limits = new Limits(50, 10_000, 10_000, 100, 0);
        SpeekException e = fail("while 1 < 2\n    let x be 1", limits);
        assertEquals(SpeekException.Kind.LIMIT, e.kind());
        assertTrue(e.detail().contains("50"));
        assertEquals(SpeekException.Kind.LIMIT, fail("repeat 1000 times\n    let x be 1", limits).kind());
    }

    @Test
    void outputLimit() {
        Limits limits = new Limits(1_000_000, 20, 10_000, 100, 0);
        assertEquals(SpeekException.Kind.LIMIT, fail("repeat 100 times\n    say \"hello\"", limits).kind());
    }

    @Test
    void stringLengthLimit() {
        Limits limits = new Limits(1_000_000, 10_000, 100, 100, 0);
        assertEquals(SpeekException.Kind.LIMIT, fail("let s be \"ab\"\nrepeat 20 times\n    let s be s + s", limits).kind());
    }

    @Test
    void callDepthLimit() {
        Limits limits = new Limits(1_000, 10_000, 10_000, 20, 0);
        SpeekException e = fail("define f\n    call f\ncall f", limits);
        assertEquals(SpeekException.Kind.LIMIT, e.kind());
        assertTrue(e.detail().contains("20"));
    }

    @Test
    void timeoutLimit() {
        Limits limits = new Limits(Long.MAX_VALUE, 10_000, 10_000, 100, 50);
        SpeekException e = fail("while 1 < 2\n    let x be 1", limits);
        assertEquals(SpeekException.Kind.LIMIT, e.kind());
        assertTrue(e.detail().contains("50 ms"));
    }

    @Test
    void interruptedProgramStops() {
        Thread.currentThread().interrupt();
        try {
            assertTrue(fail("say 1").detail().contains("stopped"));
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void longExpressionsRunOnALargeStack() throws InterruptedException {
        String source = "say " + "1 + ".repeat(2000) + "1";
        List<List<String>> out = new ArrayList<>();
        Thread thread = new Thread(null, () -> out.add(run(source)), "big-stack", 16L * 1024 * 1024);
        thread.start();
        thread.join();
        assertEquals(List.of(List.of("2001")), out);
    }

    @Test
    void stackOverflowIsReportedAsALimit() {
        Limits limits = new Limits(Long.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, 1_000_000, 0);
        List<String> out = new ArrayList<>();
        Thread thread = new Thread(null, () -> {
            RunResult r = new Interpreter().run("define f\n    call f\ncall f", new ExecutionContext(out::add, limits));
            out.add(r.errors().get(0).kind().name());
        }, "small-stack", 256 * 1024);
        thread.start();
        try {
            thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        assertEquals(List.of("LIMIT"), out);
    }
}
