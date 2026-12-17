package dev.speek.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = {
        "speek.sandbox.timeout-millis=300",
        "speek.sandbox.requests-per-minute=1000",
        "speek.cors.allowed-origins=http://localhost:5173"
})
@AutoConfigureMockMvc
class RunControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private ResultActions run(String code) throws Exception {
        return mvc.perform(post("/api/run").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("code", code))));
    }

    @Test
    void runsAProgramAndReturnsEveryStage() throws Exception {
        run("let x be 2\nsay x * 3\nsay \"hi \" + x")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.output").value("6\nhi 2"))
                .andExpect(jsonPath("$.errors", hasSize(0)))
                .andExpect(jsonPath("$.tokens[0].type").value("LET"))
                .andExpect(jsonPath("$.tokens[0].line").value(1))
                .andExpect(jsonPath("$.tokens[0].column").value(1))
                .andExpect(jsonPath("$.ast.type").value("Program"))
                .andExpect(jsonPath("$.ast.children[0].type").value("Let"))
                .andExpect(jsonPath("$.ast.children[1].children[0].label").value("*"))
                .andExpect(jsonPath("$.timeMs").isNumber());
    }

    @Test
    void runtimeErrorsKeepOutputAndAst() throws Exception {
        run("say 1\nsay missing")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.output").value("1"))
                .andExpect(jsonPath("$.errors[0].kind").value("RUNTIME"))
                .andExpect(jsonPath("$.errors[0].line").value(2))
                .andExpect(jsonPath("$.errors[0].column").value(5))
                .andExpect(jsonPath("$.ast.type").value("Program"));
    }

    @Test
    void syntaxErrorsAreAllReportedWithoutAst() throws Exception {
        run("let x\nsay 1\nlet y")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors", hasSize(2)))
                .andExpect(jsonPath("$.errors[0].kind").value("SYNTAX"))
                .andExpect(jsonPath("$.errors[1].line").value(3))
                .andExpect(jsonPath("$.ast").value(nullValue()))
                .andExpect(jsonPath("$.tokens[0].type").value("LET"));
    }

    @Test
    void lexicalErrorsStillReturnTokens() throws Exception {
        run("say @")
                .andExpect(jsonPath("$.errors[0].kind").value("LEXICAL"))
                .andExpect(jsonPath("$.tokens[0].type").value("SAY"));
    }

    @Test
    void infiniteLoopsHitALimit() throws Exception {
        run("while 1 < 2\n    say \"x\"")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors[0].kind").value("LIMIT"))
                .andExpect(jsonPath("$.timeMs", lessThan(2000)));
    }

    @Test
    void slowProgramsAreStoppedByTheTimeout() throws Exception {
        String fib = "define fib with n\n    if n < 2 then\n        give back n\n"
                + "    give back (call fib with n - 1) + (call fib with n - 2)\nsay call fib with 40";
        run(fib)
                .andExpect(jsonPath("$.errors[0].kind").value("LIMIT"))
                .andExpect(jsonPath("$.errors[0].message", containsString("300 ms")))
                .andExpect(jsonPath("$.timeMs", lessThan(1500)));
    }

    @Test
    void runawayRecursionHitsTheDepthLimit() throws Exception {
        run("define f\n    call f\ncall f")
                .andExpect(jsonPath("$.errors[0].kind").value("LIMIT"))
                .andExpect(jsonPath("$.errors[0].message", containsString("100 levels")));
    }

    @Test
    void longExpressionsRunAndTheirTreeIsTrimmed() throws Exception {
        run("say " + "1 + ".repeat(2000) + "1")
                .andExpect(jsonPath("$.output").value("2001"))
                .andExpect(jsonPath("$.ast.children[0].type").value("Say"));
    }

    @Test
    void missingCodeIsABadRequest() throws Exception {
        mvc.perform(post("/api/run").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("code is required"));
    }

    @Test
    void malformedJsonIsABadRequest() throws Exception {
        mvc.perform(post("/api/run").contentType(MediaType.APPLICATION_JSON).content("{nope"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("JSON")));
    }

    @Test
    void wrongContentTypeIsRejected() throws Exception {
        mvc.perform(post("/api/run").contentType(MediaType.TEXT_PLAIN).content("say 1"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void wrongMethodAndUnknownPaths() throws Exception {
        mvc.perform(get("/api/run")).andExpect(status().isMethodNotAllowed());
        mvc.perform(get("/api/nothing")).andExpect(status().isNotFound());
    }

    @Test
    void codeOverTheCharacterLimitIsRejected() throws Exception {
        run("say 1\n".repeat(2_000))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("10000 characters")));
    }

    @Test
    void oversizedBodiesAreRejectedBeforeParsing() throws Exception {
        mvc.perform(post("/api/run").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + "a".repeat(40_000) + "\"}"))
                .andExpect(status().isPayloadTooLarge());
    }

    @Test
    void healthLimitsAndDocs() throws Exception {
        mvc.perform(get("/api/health")).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/api/limits"))
                .andExpect(jsonPath("$.timeoutMillis").value(300))
                .andExpect(jsonPath("$.maxCodeChars").value(10000));
        mvc.perform(get("/api/openapi.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/run']").exists());
        mvc.perform(get("/api/docs")).andExpect(status().is3xxRedirection());
    }

    @Test
    void corsAllowsTheConfiguredOrigin() throws Exception {
        mvc.perform(options("/api/run")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }
}
