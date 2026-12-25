package tn.esprit.mrgarita.reviews.service.translation;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.mrgarita.reviews.entity.Review;
import tn.esprit.mrgarita.reviews.entity.ReviewTranslation;
import tn.esprit.mrgarita.reviews.exception.ApiException;
import tn.esprit.mrgarita.reviews.repository.ReviewTranslationRepository;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Gives a review in English, French or Arabic. A translation is made once by LibreTranslate,
 * saved in ReviewTranslation, then reused. Must be called inside a transaction.
 */
@Service
@RequiredArgsConstructor
public class TranslationService {

    public static final Set<String> LANGUAGES = Set.of("en", "fr", "ar");

    private final Translator translator;
    private final ReviewTranslationRepository translationRepository;

    /** Checks the ?lang= parameter. Null or blank means "no translation". */
    public static String checkLanguage(String lang) {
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
    public String detect(String text) {
        return translator.detect(text).map(l -> l.toLowerCase(Locale.ROOT)).filter(LANGUAGES::contains).orElse(null);
    }

    /** The saved or new translation, or empty when the text is already in that language or nothing answers. */
    public Optional<ReviewTranslation> translate(Review review, String target) {
        if (target == null || target.equals(review.getOriginalLanguage())) {
            return Optional.empty();
        }
        Optional<ReviewTranslation> saved = translationRepository.findByReviewIdAndLanguage(review.getId(), target);
        if (saved.isPresent()) {
            return saved;
        }
        String source = review.getOriginalLanguage();
        Optional<String> comment = translate(review.getComment(), source, target);
        if (review.getComment() != null && !review.getComment().isBlank() && comment.isEmpty()) {
            return Optional.empty();
        }
        ReviewTranslation translation = new ReviewTranslation();
        translation.setReview(review);
        translation.setLanguage(target);
        translation.setComment(comment.orElse(review.getComment()));
        if (review.getReply() != null) {
            String replyLanguage = review.getReply().getLanguage();
            if (target.equals(replyLanguage)) {
                translation.setReply(review.getReply().getContent());
            } else {
                translate(review.getReply().getContent(), replyLanguage, target).ifPresent(translation::setReply);
            }
        }
        review.getTranslations().add(translation);
        return Optional.of(translationRepository.save(translation));
    }

    private Optional<String> translate(String text, String source, String target) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        return translator.translate(text, source, target);
    }
}
