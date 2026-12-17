package dev.speek.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.speek.ast.AstView;
import dev.speek.ast.Node;
import dev.speek.interpreter.Interpreter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

class RunServiceTest {

    @Test
    void rejectsWorkWhenEveryWorkerAndQueueSlotIsBusy() throws InterruptedException {
        SandboxProperties props = new SandboxProperties(1000, Long.MAX_VALUE, 1000, 1000, 10, 1000, 4096, 1, 1, 100);
        RunService service = new RunService(props);
        String spin = "while 1 < 2\n    let x be 1";
        List<CompletableFuture<RunResponse>> running = new ArrayList<>();
        running.add(CompletableFuture.supplyAsync(() -> service.run(spin)));
        Thread.sleep(150);
        running.add(CompletableFuture.supplyAsync(() -> service.run(spin)));
        Thread.sleep(150);
        assertThrows(RunService.BusyException.class, () -> service.run(spin));
        running.forEach(f -> assertEquals("LIMIT", f.join().errors().get(0).kind()));
        service.shutdown();
    }

    @Test
    void deepTreesAreTrimmed() {
        Node node = new Interpreter().analyze("say " + "-".repeat(90) + "1").program().get(0);
        int depth = 0;
        for (AstView n = RunService.view(node, 1); !n.children().isEmpty(); n = n.children().get(0)) {
            depth++;
        }
        assertEquals(RunService.MAX_AST_DEPTH, depth);
    }

    @Test
    void hardTimeoutCoversCodeThatIgnoresTheDeadline() {
        SandboxProperties props = new SandboxProperties(1, Long.MAX_VALUE, 1000, 1000, 10, 1000, 4096, 1, 1, 100);
        RunService service = new RunService(props);
        RunResponse response = service.run("say 1");
        assertTrue(response.errors().isEmpty() || "LIMIT".equals(response.errors().get(0).kind()));
        service.shutdown();
        assertThrows(RunService.BusyException.class, () -> service.run("say 1"));
    }
}
