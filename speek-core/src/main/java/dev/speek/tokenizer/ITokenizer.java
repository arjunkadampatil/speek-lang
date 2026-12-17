package dev.speek.tokenizer;

import dev.speek.error.SpeekException;
import java.util.List;

public interface ITokenizer {

    List<Token> tokenize();

    List<Token> tokens();

    List<SpeekException> errors();
}
