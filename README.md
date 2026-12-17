# SPEEK

[![Live demo](https://img.shields.io/badge/live%20demo-speek--lang.vercel.app-4F46E5)](https://speek-lang.vercel.app)
[![API docs](https://img.shields.io/badge/API%20docs-Swagger%20UI-06B6D4)](https://speek-api.onrender.com/api/docs)
[![CI](https://github.com/arjunkadampatil/speek-lang/actions/workflows/ci.yml/badge.svg)](https://github.com/arjunkadampatil/speek-lang/actions/workflows/ci.yml)
![Java 17](https://img.shields.io/badge/Java-17-4F46E5)
![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-4F46E5)
![React 19](https://img.shields.io/badge/React-19-06B6D4)
![Core coverage](https://img.shields.io/badge/core%20coverage-98%25-06B6D4)
![License: MIT](https://img.shields.io/badge/license-MIT-64748B)

**SPEEK (Simple Plain English Execution Kit) is a scripting language that reads like English. It has a hand-written interpreter in pure Java and a web playground that shows how each program is tokenized, parsed and run.**

## Live demo

| | URL |
| --- | --- |
| Playground | **https://speek-lang.vercel.app** |
| API | https://speek-api.onrender.com ([health check](https://speek-api.onrender.com/api/health)) |
| API docs (Swagger UI) | https://speek-api.onrender.com/api/docs |

> **Cold start:** the API runs on Render's free plan, which puts the server to sleep after about 15 minutes without traffic. The first run after that can take 30 to 60 seconds while it wakes up; later runs answer in milliseconds.

![The SPEEK Playground: typing a program, running it, then viewing its tokens and syntax tree](docs/playground.gif)

```speek
define factorial with n
    if n is at most 1 then
        give back 1
    give back n * call factorial with n - 1

let i be 1
while i is at most 6
    say i + "! = " + call factorial with i
    let i be i + 1
```

## Contents

- [Live demo](#live-demo)
- [Features](#features)
- [Screenshots](#screenshots)
- [Architecture](#architecture)
- [Language reference](#language-reference)
- [Tech stack](#tech-stack)
- [Run it locally](#run-it-locally)
- [Environment variables](#environment-variables)
- [API](#api)
- [Tests](#tests)
- [Deployment](#deployment)
- [Project structure](#project-structure)
- [Roadmap](#roadmap)
- [Team and credits](#team-and-credits)

## Features

**Language and interpreter (`speek-core`, no dependencies)**

- A tokenizer, a recursive-descent parser, an AST and a tree-walking interpreter, all written by hand.
- Variables, arithmetic with correct precedence and brackets, and text joined with `+`.
- `if` / `else if` / `else`, `repeat N times` and `while` loops, nested to any depth with indentation.
- Functions with parameters, return values (`give back`) and recursion, each call with its own scope.
- Comparisons in words (`is at least`) or symbols (`>=`).
- Errors give the line and column, explain the problem in plain English, and point at the code with a caret.
- The parser recovers after an error, so you see every syntax error in one run.
- A CLI with `--tokens` and `--ast` to inspect each stage.

**Playground (`speek-api` + `frontend`)**

- A CodeMirror editor with SPEEK syntax highlighting, red underlines on errors, and Run on Ctrl+Enter.
- Tabs for output, a coloured token table and an interactive syntax tree that you can pan, zoom and fold.
- All 12 example programs in a menu.
- Share links that keep the program in the URL hash, so nothing is stored on a server.
- A built-in language reference, light and dark mode, and a layout that works down to 360 px wide.
- A sandboxed run endpoint:
  - limits on run time (2 s), loop steps (100,000), output size (10,000 characters), text length and call depth;
  - a request-size limit;
  - per-client rate limiting;
  - a fixed worker pool.

## Screenshots

| Light | Dark |
| --- | --- |
| ![Editor and output in light mode](docs/playground-light.png) | ![Editor and syntax tree in dark mode](docs/playground-dark.png) |
| ![Token table for the factorial program](docs/tokens.png) | ![Syntax tree for the factorial program](docs/ast.png) |
| ![A runtime error listed with its line and column, with the reference panel open](docs/errors.png) | ![The playground at 360 px wide](docs/mobile.png) |

## Architecture

```mermaid
flowchart LR
  subgraph Browser
    UI["React playground<br/>CodeMirror editor, token table, AST tree"]
  end
  subgraph Vercel
    Static["Static build"]
    Rewrite["Rewrite of /api/*"]
  end
  subgraph Render["Render (Docker)"]
    Guard["RequestGuardFilter<br/>size limit + rate limit"]
    Controller["RunController<br/>POST /api/run"]
    Pool["RunService<br/>worker pool, hard timeout"]
    subgraph Core["speek-core"]
      direction LR
      T["Tokenizer"] --> P["Parser"] --> AST["AST<br/>Instructions + Expressions"] --> I["Interpreter<br/>Environment, ExecutionContext"]
    end
  end
  UI --> Static
  UI -- "fetch /api/run" --> Rewrite --> Guard --> Controller --> Pool --> Core
  Core -- "output, tokens, ast, errors, timeMs" --> UI
```

How a program is processed:

1. **Tokenizer:** reads the source one character at a time. It produces `Token(type, value, line, column)` records and turns indentation into `INDENT` and `DEDENT` tokens, the way Python does.
2. **Parser:** a recursive-descent parser builds `Instruction` nodes (statements) that contain `Expression` trees. Precedence comes from the grammar: comparison, then `+ -`, then `* /`, then unary minus. When a statement fails to parse, the parser skips to the next line and continues.
3. **Interpreter:** walks the tree against an `Environment<V>`, the generic, scoped variable store. An `ExecutionContext` holds the output sink, the function table and the sandbox limits, which are checked at every statement and loop iteration.

The interface-driven design from the course project is kept: `ITokenizer`, `IParser`, `Expression<T>` and `Instruction`. The `Interpreter` takes its tokenizer and parser as factories, so each stage can be swapped out or tested on its own.

## Language reference

| Syntax | Meaning |
| --- | --- |
| `let x be 10` | Create or change a variable |
| `say x * 2` | Print a value |
| `say "Total: " + x` | Join text with `+` (numbers are formatted) |
| `if x is greater than 5 then` | Run the indented block when the test is true |
| `else if x == 5 then` / `else` | Other branches |
| `repeat 3 times` | Run the block a fixed number of times |
| `while x is less than 10` | Run the block while the test is true |
| `define add with a and b` | Create a function (parameters separated by `and` or `,`) |
| `give back a + b` | Return a value from a function |
| `call add with 2 and 3` | Call a function, as a statement or inside an expression |
| `(1 + 2) * 3`, `-x` | Brackets and unary minus |
| `# note` | Comment |

**Comparisons:** `is greater than` / `>`, `is less than` / `<`, `is at least` / `>=`, `is at most` / `<=`, `is equal to` / `==`, `is not equal to` / `!=`.

**Rules:**
- Lines that belong to an `if`, loop or function are indented. Spaces or tabs both work, as long as each block is consistent.
- A function must be defined before it is called.
- When a call is used as an argument to another call, put it in brackets: `call add with (call mul with 2 and 3) and 4`.
- Keywords are case-insensitive and cannot be used as variable names.

**Grammar (simplified):**

```text
program     := statement*
statement   := "let" NAME "be" expr
             | "say" expr
             | "if" expr "then" block ("else" ("if" ... | block))?
             | "repeat" expr "times" block
             | "while" expr block
             | "define" NAME ("with" NAME (("and" | ",") NAME)*)? block
             | "give" "back" expr
             | call
block       := NEWLINE INDENT statement+ DEDENT
expr        := additive (comparison additive)?
additive    := term (("+" | "-") term)*
term        := unary (("*" | "/") unary)*
unary       := "-" unary | primary
primary     := NUMBER | STRING | NAME | call | "(" expr ")"
call        := "call" NAME ("with" expr (("and" | ",") expr)*)?
```

### CLI

```bash
./mvnw -q -pl speek-core package -DskipTests
java -jar speek-core/target/speek-core-1.0.0.jar examples/09-factorial.speek
java -jar speek-core/target/speek-core-1.0.0.jar --tokens examples/03-conditional.speek
java -jar speek-core/target/speek-core-1.0.0.jar --ast examples/08-functions.speek
```

```text
Runtime error at line 2, column 5: Variable 'y' has no value yet. Create it first with 'let y be ...'.
  2 | say y
    |     ^
```

## Tech stack

| Layer | Technology |
| --- | --- |
| Interpreter | Java 17, no runtime dependencies |
| API | Spring Boot 3.5 (Web, Validation), springdoc-openapi (Swagger UI) |
| Build | Maven multi-module project with the Maven Wrapper; JaCoCo coverage gate at 80% |
| Frontend | React 19, Vite, Tailwind CSS 4, CodeMirror 6, react-d3-tree, lz-string |
| Design | Inter and Plus Jakarta Sans, indigo `#4F46E5` with cyan `#06B6D4` accents, slate neutrals |
| Tests | JUnit 5, Spring MockMvc, Vitest with Testing Library, Playwright (Chrome) |
| CI and deploy | GitHub Actions, Docker (Render), Vercel |

## Run it locally

You need JDK 17 or newer and Node.js 22.

```bash
git clone https://github.com/arjunkadampatil/speek-lang.git
cd speek-lang

# API on http://localhost:8080 (Swagger UI at /api/docs)
./mvnw -q install -DskipTests
java -jar speek-api/target/speek-api-1.0.0.jar

# Playground on http://localhost:5173 (proxies /api to the local API)
cd frontend
npm install
npm run dev
```

On Windows, use `mvnw.cmd` in place of `./mvnw`. To run the API in Docker instead, use `docker build -t speek-api . && docker run -p 8080:8080 speek-api`.

## Environment variables

None are required: every value has a sensible default. Copy [`frontend/.env.example`](frontend/.env.example) to change the local proxy target.

**API (`speek-api`)**

| Variable | Default | Purpose |
| --- | --- | --- |
| `PORT` | `8080` | HTTP port (Render sets this automatically) |
| `ALLOWED_ORIGINS` | _(empty)_ | Comma-separated origins allowed by CORS. Leave empty when the frontend reaches the API through the Vercel rewrite (same origin). |
| `RATE_LIMIT_PER_MINUTE` | `30` | Runs allowed per client per minute |
| `SANDBOX_TIMEOUT_MS` | `2000` | Maximum run time per program |
| `SANDBOX_MAX_LOOP_ITERATIONS` | `100000` | Total loop iterations per run |
| `SANDBOX_MAX_OUTPUT_CHARS` | `10000` | Maximum output size |
| `SANDBOX_WORKERS` | `4` | Programs that can run at the same time |

**Frontend (local only)**

| Variable | Default | Purpose |
| --- | --- | --- |
| `API_PROXY_TARGET` | `http://localhost:8080` | Where `npm run dev` and `npm run preview` send `/api` requests |

## API

Interactive documentation is served at **`/api/docs`** (Swagger UI), and the OpenAPI document at `/api/openapi.json`.

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/api/run` | Tokenize, parse and run a program in the sandbox |
| `GET` | `/api/health` | Health check, returns `{"status":"UP"}` |
| `GET` | `/api/limits` | The sandbox limits applied to every run |

```http
POST /api/run
Content-Type: application/json

{ "code": "let x be 2\nsay x * 3\nsay y" }
```

```json
{
  "output": "6",
  "tokens": [{ "type": "LET", "value": "let", "line": 1, "column": 1 }, "..."],
  "ast": { "type": "Program", "label": "", "line": 1, "column": 1, "children": ["..."] },
  "errors": [{
    "kind": "RUNTIME",
    "message": "Runtime error at line 3, column 5: Variable 'y' has no value yet. Create it first with 'let y be ...'.",
    "line": 3,
    "column": 5
  }],
  "timeMs": 2
}
```

Errors in the program itself (`LEXICAL`, `SYNTAX`, `RUNTIME`, `LIMIT`) come back with status 200, alongside any output produced before the error. HTTP errors are used only for bad requests:

| Status | When |
| --- | --- |
| 400 | Missing `code`, malformed JSON, or code longer than 10,000 characters |
| 411 / 413 | No `Content-Length` header, or a body over 32 KB |
| 429 | More than the rate limit; a `Retry-After` header is included |
| 503 | Every sandbox worker is busy |

How the sandbox works:
- Each program runs on its own worker thread with a 16 MB stack, so deeply nested expressions don't overflow.
- The interpreter checks the deadline, the loop budget and thread interruption at every statement and loop iteration.
- The service also enforces a hard timeout and cancels the worker if it is exceeded.
- Syntax trees deeper than 64 levels are trimmed in the response.

## Tests

| Suite | Tests | What it covers |
| --- | --- | --- |
| `speek-core` (JUnit 5) | 112 | Tokenizer, parser, precedence, every instruction, scoping, error positions and recovery, every sandbox limit, CLI, all examples |
| `speek-api` (JUnit 5 + MockMvc) | 24 | The run endpoint, validation, size and rate limits, timeouts, busy workers, AST trimming, CORS, OpenAPI |
| `frontend` (Vitest + Testing Library) | 24 | Highlighting, share links, diagnostics, API client, the whole app with a mocked API |
| `frontend/e2e` (Playwright) | 6 flows × 2 viewports | Real Chrome against the production build and the real API. Fails on any page error, console error or HTTP 5xx. |

Coverage (JaCoCo; the build fails below 80%):

| Module | Line coverage | Branch coverage |
| --- | --- | --- |
| `speek-core` | 97.8% | 92.4% |
| `speek-api` | 89.4% | 87.5% |

Lighthouse scores for the production build, in the order performance / accessibility / best practices / SEO: **98 / 100 / 100 / 100** on mobile and **100 / 100 / 100 / 100** on desktop.

```bash
./mvnw verify                          # Java tests and coverage gate
cd frontend && npm run lint && npm test
npx playwright test                    # starts the API jar and the production preview itself
```

CI ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)) runs four jobs on every push:
1. the backend tests with the coverage gate;
2. frontend lint, unit tests and build;
3. the Playwright smoke test against the production build;
4. a Docker build with a container health check.

## Deployment

- **API:** [`render.yaml`](render.yaml) is a Render blueprint for a Docker web service called `speek-api` (free plan, Singapore region, health check at `/api/health`). The [`Dockerfile`](Dockerfile) is a multi-stage build that runs on a Java 17 JRE as a non-root user. The container uses about 160 MB of memory.
- **Frontend:** Vercel with the root directory set to `frontend`. [`frontend/vercel.json`](frontend/vercel.json) rewrites `/api/*` to the Render service, so the browser only ever talks to one origin. Examples are read from `../examples` at build time, so keep Vercel's "Include files outside the root directory" setting on (it is on by default).

## Project structure

```text
speek-lang/
├── speek-core/                 Interpreter library and CLI (no dependencies)
│   └── src/main/java/dev/speek/
│       ├── tokenizer/          TokenType, Token, ITokenizer, Tokenizer
│       ├── parser/             IParser, Parser
│       ├── ast/                Node, Expression<T>, Number/String/Variable/BinaryOp/Negate/Call nodes, AstView
│       ├── instructions/       Instruction, Block, Assign/Print/If/Repeat/While/Define/Return/Call
│       ├── environment/        Environment<V> (scoped variable store)
│       ├── runtime/            ExecutionContext, Limits, Values, ReturnSignal
│       ├── interpreter/        Interpreter, RunResult
│       ├── error/              SpeekException, ErrorFormatter
│       └── cli/                Main (--tokens, --ast)
├── speek-api/                  Spring Boot REST API (sandbox, rate limit, OpenAPI)
├── frontend/                   React playground (Vite, Tailwind, CodeMirror, react-d3-tree, Playwright)
├── examples/                   12 example programs, used by the tests and the playground
├── docs/                       Screenshots and demo GIF
├── Dockerfile, render.yaml     API deployment
└── pom.xml, mvnw               Maven parent project and wrapper
```

## Roadmap

- Lists and a `for each` loop
- `and` / `or` / `not` in conditions, and a modulo operator
- Run programs step by step in the playground, highlighting the current line and showing variables
- Hoist function definitions so a function can be called before it is defined
- An LSP-style autocompletion for keywords and names already defined

## Team and credits

SPEEK began as a three-person group project for the **Advanced Object-Oriented Programming in Java** course at **Sitare University**. This repository is a continuation of that project, with the full commit history of the original course repository imported.

| Member | Contribution to the original course project |
| --- | --- |
| **Hiranya Patil** ([@hiranya25](https://github.com/hiranya25)) | The tokenizer (`Token`, `TokenType`, `ITokenizer`, `Tokenizer`), the generic `Environment`, the `IParser` interface, `Main`, and the six example programs |
| **Guman Singh Rajpoot** ([@Guman-Singh-Rajpoot](https://github.com/Guman-Singh-Rajpoot)) | The parser: statement parsing, expression precedence and the if/else and repeat blocks |
| **Arjun Kadam** ([@arjunkadampatil](https://github.com/arjunkadampatil)) | The AST nodes, every instruction class, the interpreter, and the project README |

**Added in this version (by Arjun Kadam):**

- **Build:** a Maven multi-module project with the Maven Wrapper, targeting Java 17.
- **Tokenizer:** rewritten to produce `INDENT`/`DEDENT` tokens (so blocks can nest), 1-based columns, string escapes, and collection of every lexical error.
- **Parser:** `while` loops, functions (`define`, `call`, `give back`), `else if`, brackets, unary minus, word and symbol comparisons, and string concatenation; it recovers after a syntax error to report several at once.
- **Errors:** line and column on every error, with source excerpts.
- **Runtime:** scoped environments for function calls, and an `ExecutionContext` with sandbox limits.
- **CLI:** the `--tokens` and `--ast` flags.
- **Tests:** 112 JUnit 5 tests for the core with a JaCoCo gate (98% line coverage).
- **API:** the Spring Boot playground API with sandboxing, rate limiting, OpenAPI docs and 24 tests.
- **Playground:** the React app, with 24 unit tests and a Playwright smoke test.
- **Delivery:** CI, the Docker and Render setup, and the Vercel config.

The original course examples (`examples/01` to `06`) produce exactly the same output as before, and a test checks this.

## License

[MIT](LICENSE)
