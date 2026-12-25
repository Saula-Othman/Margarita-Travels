package tn.esprit.mrgarita.reviews.service.moderation;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.reviews.entity.BadWord;
import tn.esprit.mrgarita.reviews.exception.ApiException;
import tn.esprit.mrgarita.reviews.repository.BadWordRepository;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Checks a comment against the forbidden words. The list is kept in memory and reloaded
 * each time an admin adds or removes a word.
 */
@Component
@RequiredArgsConstructor
public class BadWordsFilter {

    private final BadWordRepository badWordRepository;

    private volatile Set<String> words;

    public boolean containsBadWord(String text) {
        Set<String> list = words();
        return !list.isEmpty() && TextNormalizer.candidates(text).stream().anyMatch(list::contains);
    }

    /** Refuses the text with 400 when it contains a forbidden word. */
    public void check(String text) {
        if (containsBadWord(text)) {
            throw ApiException.badRequest("Your comment contains words that are not allowed. Please change it.");
        }
    }

    public void reload() {
        words = badWordRepository.findAll().stream().map(BadWord::getWord).collect(Collectors.toUnmodifiableSet());
    }

    private Set<String> words() {
        if (words == null) {
            reload();
        }
        return words;
    }
}
