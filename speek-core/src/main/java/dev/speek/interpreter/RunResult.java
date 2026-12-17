package dev.speek.interpreter;

import dev.speek.error.SpeekException;
import dev.speek.instructions.Instruction;
import dev.speek.tokenizer.Token;
import java.util.List;

public record RunResult(List<Token> tokens, List<Instruction> program, List<SpeekException> errors) {

    public boolean ok() {
        return errors.isEmpty();
    }
}
