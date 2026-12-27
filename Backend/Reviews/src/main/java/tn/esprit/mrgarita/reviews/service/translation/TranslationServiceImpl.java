package tn.esprit.mrgarita.reviews.service.translation;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.mrgarita.reviews.entity.Review;
import tn.esprit.mrgarita.reviews.entity.ReviewTranslation;
import tn.esprit.mrgarita.reviews.repository.ReviewTranslationRepository;

import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TranslationServiceImpl implements TranslationService {

    private final Translator translator;
    private final ReviewTranslationRepository translationRepository;

    @Override
    public String detect(String text) {
        return translator.detect(text).map(l -> l.toLowerCase(Locale.ROOT)).filter(LANGUAGES::contains).orElse(null);
    }

    @Override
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
