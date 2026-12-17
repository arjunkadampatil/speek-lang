package dev.speek.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@Tag(name = "Playground")
public class RunController {

    private final RunService runService;
    private final SandboxProperties properties;

    public RunController(RunService runService, SandboxProperties properties) {
        this.runService = runService;
        this.properties = properties;
    }

    @PostMapping("/run")
    @Operation(summary = "Run a SPEEK program",
            description = "Tokenizes, parses and runs the code in a sandbox. Program errors are returned in "
                    + "'errors' with status 200; only bad requests get a 4xx status.")
    @ApiResponse(responseCode = "200", description = "The program was processed")
    @ApiResponse(responseCode = "400", description = "The request body is missing or the code is too long")
    @ApiResponse(responseCode = "413", description = "The request body is too large")
    @ApiResponse(responseCode = "429", description = "Too many requests from this client")
    @ApiResponse(responseCode = "503", description = "All sandbox workers are busy")
    public RunResponse run(@Valid @RequestBody RunRequest request) {
        if (request.code().length() > properties.maxCodeChars()) {
            throw new ApiErrors.BadRequest("Code is longer than " + properties.maxCodeChars() + " characters.");
        }
        return runService.run(request.code());
    }

    @GetMapping("/health")
    @Operation(summary = "Health check")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @GetMapping("/limits")
    @Operation(summary = "Sandbox limits applied to every run")
    public Map<String, Object> limits() {
        return Map.of(
                "timeoutMillis", properties.timeoutMillis(),
                "maxLoopIterations", properties.maxLoopIterations(),
                "maxOutputChars", properties.maxOutputChars(),
                "maxCallDepth", properties.maxCallDepth(),
                "maxCodeChars", properties.maxCodeChars(),
                "requestsPerMinute", properties.requestsPerMinute());
    }
}
