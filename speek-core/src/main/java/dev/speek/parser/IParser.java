package dev.speek.parser;

import dev.speek.error.SpeekException;
import dev.speek.instructions.Instruction;
import java.util.List;

public interface IParser {

    List<Instruction> parse();

    List<SpeekException> errors();
}
