package tn.esprit.mrgarita.reviews.service.translation;

import java.util.Optional;

/** Detects and translates text. Empty when the translator is off or does not answer. */
public interface Translator {

    Optional<String> detect(String text);

    Optional<String> translate(String text, String source, String target);
}
