package dev.speek.api;

import dev.speek.ast.AstView;
import dev.speek.ast.Node;
import dev.speek.interpreter.Interpreter;
import dev.speek.interpreter.RunResult;
import dev.speek.runtime.ExecutionContext;
import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Service;

@Service
public class RunService {

    private static final long STACK_BYTES = 16L * 1024 * 1024;
    private static final long GRACE_MILLIS = 1_000;
    static final int MAX_AST_DEPTH = 64;

    private final SandboxProperties properties;
    private final Interpreter interpreter = new Interpreter();
    private final ThreadPoolExecutor executor;

    public RunService(SandboxProperties properties) {
        this.properties = properties;
        AtomicInteger count = new AtomicInteger();
        this.executor = new ThreadPoolExecutor(properties.workers(), properties.workers(), 0, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(properties.queueSize()),
                task -> {
                    Thread thread = new Thread(null, task, "speek-run-" + count.incrementAndGet(), STACK_BYTES);
                    thread.setDaemon(true);
                    return thread;
                });
    }

    public RunResponse run(String code) {
        long start = System.nanoTime();
        Future<RunResponse> future;
        try {
            future = executor.submit(() -> {
                List<String> lines = new ArrayList<>();
                RunResult result = interpreter.run(code, new ExecutionContext(lines::add, properties.limits()));
                return response(result, lines, start);
            });
        } catch (RejectedExecutionException e) {
            throw new BusyException();
        }
        try {
            RunResponse response = future.get(properties.timeoutMillis() + GRACE_MILLIS, TimeUnit.MILLISECONDS);
            return new RunResponse(response.output(), response.tokens(), response.ast(), response.errors(),
                    elapsed(start));
        } catch (TimeoutException e) {
            future.cancel(true);
            return new RunResponse("", List.of(), null,
                    List.of(RunResponse.ErrorView.limit("The program ran for more than "
                            + properties.timeoutMillis() + " ms.")), elapsed(start));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            throw new BusyException();
        } catch (ExecutionException e) {
            throw new IllegalStateException("Interpreter failed", e.getCause());
        }
    }

    private RunResponse response(RunResult result, List<String> lines, long start) {
        String output;
        synchronized (lines) {
            output = String.join("\n", lines);
        }
        return new RunResponse(
                output,
                result.tokens().stream().map(RunResponse.TokenView::of).toList(),
                result.program().isEmpty() && !result.ok() ? null : new AstView("Program", "", 1, 1,
                        result.program().stream().map(n -> view(n, 1)).toList()),
                result.errors().stream().map(RunResponse.ErrorView::of).toList(),
                elapsed(start));
    }

    static AstView view(Node node, int depth) {
        List<AstView> children = depth >= MAX_AST_DEPTH && !node.children().isEmpty()
                ? List.of(new AstView("Hidden", "deeper nodes not shown", node.line(), node.column(), List.of()))
                : node.children().stream().map(child -> view(child, depth + 1)).toList();
        return new AstView(node.type(), node.label(), node.line(), node.column(), children);
    }

    private static long elapsed(long start) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
    }

    @PreDestroy
    void shutdown() {
        executor.shutdownNow();
    }

    public static class BusyException extends RuntimeException {
        public BusyException() {
            super("The playground is busy. Try again in a moment.");
        }
    }
}
