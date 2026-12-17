package dev.speek.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.speek.TestSupport;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ExamplesTest {

    private static final Path EXAMPLES = Path.of("..", "examples");

    private static List<String> output(String name) throws IOException {
        return TestSupport.run(Files.readString(EXAMPLES.resolve(name)));
    }

    @Test
    void everyExampleRunsWithoutErrors() throws IOException {
        try (Stream<Path> files = Files.list(EXAMPLES)) {
            List<Path> examples = files.filter(p -> p.toString().endsWith(".speek")).toList();
            assertTrue(examples.size() >= 12);
            for (Path example : examples) {
                TestSupport.run(Files.readString(example), dev.speek.runtime.Limits.sandbox());
            }
        }
    }

    @Test
    void originalCourseExamplesKeepTheirOutput() throws IOException {
        assertEquals(List.of("16"), output("01-arithmetic.speek"));
        assertEquals(List.of("Sitare", "Hello from SPEEK"), output("02-strings.speek"));
        assertEquals(List.of("Pass"), output("03-conditional.speek"));
        assertEquals(List.of("1", "2", "3", "4"), output("04-repeat.speek"));
        assertEquals(List.of("100", "Values are equal"), output("05-equality.speek"));
        assertEquals(List.of("Fail", "Adult"), output("06-if-else.speek"));
    }

    @Test
    void newExamplesProduceExpectedOutput() throws IOException {
        assertEquals(List.of("5", "4", "3", "2", "1", "Liftoff!"), output("07-while.speek"));
        assertEquals(List.of("Hello, Sitare!", "2 + 3 = 5"), output("08-functions.speek"));
        assertEquals(List.of("1! = 1", "2! = 2", "3! = 6", "4! = 24", "5! = 120", "6! = 720"),
                output("09-factorial.speek"));
        assertEquals(List.of("1 2 3 4 5 ", "2 4 6 8 10 ", "3 6 9 12 15 "), output("10-nested-blocks.speek"));
        assertEquals(List.of("92 -> A", "80 -> B", "41 -> Fail"), output("11-grades.speek"));
        assertEquals(List.of("0", "1", "1", "2", "3", "5", "8", "13", "21", "34"), output("12-fibonacci.speek"));
    }
}
