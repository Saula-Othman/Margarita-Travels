package tn.esprit.mrgarita.reviews.service.ai;

import java.util.Optional;

/** Writes a text from instructions and a message. Empty when the model is off or does not answer. */
public interface ReplyGenerator {

    Optional<String> generate(String instructions, String message);
}
