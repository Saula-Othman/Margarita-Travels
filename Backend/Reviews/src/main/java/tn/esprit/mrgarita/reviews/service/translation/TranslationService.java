package tn.esprit.mrgarita.reviews.service.translation;

import tn.esprit.mrgarita.reviews.entity.Review;
import tn.esprit.mrgarita.reviews.entity.ReviewTranslation;
import tn.esprit.mrgarita.reviews.exception.ApiException;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Gives a review in English, French or Arabic. A translation is made once by LibreTranslate,
 * saved in ReviewTranslation, then reused. Must be called inside a transaction.
 */
public interface TranslationService {

    Set<String> LANGUAGES = Set.of("en", "fr", "ar");

    /** Checks the ?lang= parameter. Null or blank means "no translation". */
    static String checkLanguage(String lang) {
        if (lang == null || lang.isBlank()) {
            return null;
        }
        String code = lang.trim().toLowerCase(Locale.ROOT);
        if (!LANGUAGES.contains(code)) {
            throw ApiException.badRequest("lang must be en, fr or ar");
        }
        return code;
    }

    /** en, fr or ar, or null when it is another language or LibreTranslate does not answer. */
    String detect(String text);

    /** The saved or new translation, or empty when the text is already in that language or nothing answers. */
    Optional<ReviewTranslation> translate(Review review, String target);
}
