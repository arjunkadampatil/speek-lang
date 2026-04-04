# SPEEK Interpreter

> **Simple Plain English Execution Kit** — A fully working interpreter for a custom scripting language, built in pure Java using clean OOP design principles.

**Sitare University | Advanced Object-Oriented Programming in Java | Group Project (3 Members)**

---

## What is SPEEK?

SPEEK is a toy scripting language that reads like spoken English. This project implements a complete interpreter pipeline for it — from raw source text all the way to program output — built entirely from scratch in Java.

```speek
let x be 10
let y be 3
let result be x + y * 2
say result

if result is greater than 10 then
    say "big number"

repeat 3 times
    say "hello"
```

---

## Project Structure

```
speek-interpreter/
│
├── src/
│   ├── Main.java                        ← CLI entry point
│   │
│   ├── tokenizer/
│   │   ├── ITokenizer.java              ← Tokenizer interface
│   │   ├── TokenType.java               ← Enum of all token categories
│   │   ├── Token.java                   ← Immutable token object (type, value, line)
│   │   └── Tokenizer.java               ← Converts source string → List<Token>
│   │
│   ├── ast/
│   │   ├── Expression.java              ← Interface for all expression nodes
│   │   ├── NumberNode.java              ← Leaf node: numeric literal
│   │   ├── StringNode.java              ← Leaf node: string literal
│   │   ├── VariableNode.java            ← Leaf node: variable reference
│   │   └── BinaryOpNode.java            ← Internal node: arithmetic / comparison ops
│   │
│   ├── environment/
│   │   └── Environment.java             ← Variable store (generic HashMap wrapper)
│   │
│   ├── instructions/
│   │   ├── Instruction.java             ← Interface for all executable statements
│   │   ├── AssignInstruction.java       ← Handles: let x be <expr>
│   │   ├── PrintInstruction.java        ← Handles: say <expr>
│   │   ├── IfInstruction.java           ← Handles: if ... then (with optional else)
│   │   └── RepeatInstruction.java       ← Handles: repeat N times
│   │
│   ├── parser/
│   │   ├── IParser.java                 ← Parser interface
│   │   └── Parser.java                  ← Converts List<Token> → List<Instruction>
│   │
│   └── interpreter/
│       └── Interpreter.java             ← Connects all pipeline stages and executes
│
├── examples/
│   ├── test1.speek                      ← Arithmetic and variables
│   ├── test2.speek                      ← String output
│   ├── test3.speek                      ← If conditional
│   ├── test4.speek                      ← Repeat loop
│   ├── test5.speek                      ← If-else block (bonus)
│   └── test6.speek                      ← Equality operator (bonus)
│
└── README.md
```

---

## Interpreter Pipeline

SPEEK code is processed in three sequential stages:

```
Source Code (.speek file)
         │
         ▼  Stage 1 — Tokenizer
     List<Token>
         │
         ▼  Stage 2 — Parser
  List<Instruction>
  (each may contain an Expression tree)
         │
         ▼  Stage 3 — Interpreter + Environment
      Program Output
```

| Stage | Class | Responsibility |
|---|---|---|
| **Tokenizer** | `Tokenizer.java` | Reads source character by character; emits typed `Token` objects with line info |
| **Parser** | `Parser.java` | Consumes token list; builds `Instruction` objects containing `Expression` trees |
| **Interpreter** | `Interpreter.java` | Executes each `Instruction` against a shared `Environment` state |

**Why a tree for expressions?**  
Arithmetic has precedence — `x + y * 2` must multiply before adding. A flat token list can't capture this, but a tree can. `BinaryOpNode` nests `*` deeper than `+`, so it evaluates first automatically.

---

## SPEEK Language Reference

| Syntax | Meaning |
|---|---|
| `let x be 10` | Assign a numeric value to a variable |
| `let z be x + y * 2` | Arithmetic expression (operator precedence respected) |
| `say x` | Print the value of a variable |
| `say "hello"` | Print a string literal |
| `if x is greater than 5 then` | Conditional — body executes if true |
| `if x is less than 5 then` | Less-than comparison |
| `if x == 5 then` | Equality check *(bonus feature)* |
| `repeat 3 times` | Execute body block 3 times |
| `# comment` | Line comment — ignored by tokenizer |

> **Indentation rule:** Lines inside `if` and `repeat` blocks must be indented with at least one space or tab. The parser uses column position to detect block boundaries.

---

## How to Compile and Run

### Prerequisites
- Java 8 or above (JDK)

### Step 1 — Compile

From the project root:

```bash
javac -d bin src/Main.java src/ast/*.java src/environment/*.java src/instructions/*.java src/interpreter/*.java src/parser/*.java src/tokenizer/*.java
```

### Step 2 — Run a SPEEK program

```bash
java -cp bin Main examples/test1.speek
```

---

## Sample Programs & Expected Output

### Program 1 — Arithmetic & Variables (`test1.speek`)

```speek
let x be 10
let y be 3
let result be x + y * 2
say result
```

**Output:**
```
16
```

---

### Program 2 — String Output (`test2.speek`)

```speek
let name be "Sitare"
say name
say "Hello from SPEEK"
```

**Output:**
```
Sitare
Hello from SPEEK
```

---

### Program 3 — Conditional (`test3.speek`)

```speek
let score be 85
if score is greater than 50 then
    say "Pass"
```

**Output:**
```
Pass
```

---

### Program 4 — Repeat Loop (`test4.speek`)

```speek
let i be 1
repeat 4 times
    say i
    let i be i + 1
```

**Output:**
```
1
2
3
4
```

---

### Program 5 — If-Else (Bonus) (`test5.speek`)

```speek
let score be 40
if score is greater than 50 then
    say "Pass"
else
    say "Fail"
```

**Output:**
```
Fail
```

---

### Program 6 — Equality Operator (Bonus) (`test6.speek`)

```speek
let total be 100
if total == 100 then
    say "Values are equal"
```

**Output:**
```
Values are equal
```

---

## Bonus Features Implemented

| Feature | Description |
|---|---|
| **If-Else Support** | Full `if-then-else` blocks supported in the parser and `IfInstruction` |
| **Equality Operator (`==`)** | Direct value comparison for both numbers and strings via `BinaryOpNode` |
| **Generics in Environment** | `Environment<T>` uses Java Generics for type-safe variable storage |

---

## Class Responsibilities

### `tokenizer/` — Lexical Analysis
| Class | Role |
|---|---|
| `TokenType` | Enum listing every valid token category (keywords, operators, literals, etc.) |
| `Token` | Immutable data object holding `type`, `value`, and `line` number |
| `Tokenizer` | Walks source string character-by-character; produces a `List<Token>` |

### `ast/` — Expression Trees
| Class | Role |
|---|---|
| `Expression` | Interface with a single `evaluate(Environment)` method |
| `NumberNode` | Holds a numeric literal; returns it as `Double` on evaluate |
| `StringNode` | Holds a string literal; returns it as `String` on evaluate |
| `VariableNode` | Holds a variable name; looks it up in `Environment` on evaluate |
| `BinaryOpNode` | Holds left/right expressions and an operator; applies op and returns result |

### `environment/`
| Class | Role |
|---|---|
| `Environment` | Generic `HashMap`-backed variable store; throws `RuntimeException` on undefined variable access |

### `instructions/` — Statement Execution
| Class | Role |
|---|---|
| `Instruction` | Interface with a single `execute(Environment)` method |
| `AssignInstruction` | Evaluates an expression and stores the result in `Environment` |
| `PrintInstruction` | Evaluates an expression and prints the result to stdout |
| `IfInstruction` | Evaluates a boolean condition; runs the then-body or else-body accordingly |
| `RepeatInstruction` | Executes a body `List<Instruction>` a fixed number of times |

### `parser/` & `interpreter/`
| Class | Role |
|---|---|
| `Parser` | Consumes `List<Token>`; builds and returns `List<Instruction>` with embedded expression trees |
| `Interpreter` | Orchestrates all three pipeline stages; accepts source code string and produces output |

---

## Team Contributions

All three members contributed equally. Work was divided by pipeline stage, but every member understands the full codebase (required for viva).

| Member | Primary Responsibility | Files |
|---|---|---|
| **Member 1** | Tokenizer — Lexical analysis | `tokenizer/ITokenizer.java`, `tokenizer/TokenType.java`, `tokenizer/Token.java`, `tokenizer/Tokenizer.java` |
| **Member 2** | AST — Expression tree nodes | `ast/Expression.java`, `ast/NumberNode.java`, `ast/StringNode.java`, `ast/VariableNode.java`, `ast/BinaryOpNode.java` |
| **Member 3** | Parser · Interpreter · Instructions · Environment | `parser/`, `interpreter/`, `instructions/`, `environment/`, `src/Main.java` |

> Each member can walk through the full pipeline end-to-end and explain every design decision.

---

## OOP Design Highlights

- **Interface-driven design** — `Expression`, `Instruction`, `ITokenizer`, and `IParser` decouple each pipeline stage
- **Immutability** — `Token` fields are set in the constructor with no setters
- **Single Responsibility** — each class has exactly one well-defined job
- **Open/Closed** — adding a new instruction or operator requires no changes to existing classes
- **Generics** — `Environment<T>` provides type-safe variable storage without casting

---

*Sitare University — Advanced Object-Oriented Programming in Java*
