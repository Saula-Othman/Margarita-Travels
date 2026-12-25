package tn.esprit.mrgarita.reviews.service.moderation;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.reviews.dto.BadWordRequest;
import tn.esprit.mrgarita.reviews.dto.BadWordResponse;
import tn.esprit.mrgarita.reviews.entity.BadWord;
import tn.esprit.mrgarita.reviews.entity.WordLanguage;
import tn.esprit.mrgarita.reviews.exception.ApiException;
import tn.esprit.mrgarita.reviews.repository.BadWordRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BadWordService {

    private final BadWordRepository badWordRepository;
    private final BadWordsFilter filter;

    @Transactional(readOnly = true)
    public List<BadWordResponse> findAll() {
        return badWordRepository.findAllByOrderByLanguageAscWordAsc().stream().map(BadWordService::toResponse).toList();
    }

    @Transactional
    public BadWordResponse add(BadWordRequest request) {
        String word = TextNormalizer.normalizeWord(request.word());
        if (word.isEmpty()) {
            throw ApiException.badRequest("word must contain letters");
        }
        if (badWordRepository.existsByWord(word)) {
            throw ApiException.conflict("The word '" + word + "' is already in the list");
        }
        BadWord saved = badWordRepository.save(new BadWord(word, request.language()));
        filter.reload();
        return toResponse(saved);
    }

    /** Used at the first start: no error when the word is already there. */
    @Transactional
    public void addIfMissing(String word, WordLanguage language) {
        String normalized = TextNormalizer.normalizeWord(word);
        if (!normalized.isEmpty() && !badWordRepository.existsByWord(normalized)) {
            badWordRepository.save(new BadWord(normalized, language));
            filter.reload();
        }
    }

    @Transactional
    public void delete(Long id) {
        if (!badWordRepository.existsById(id)) {
            throw ApiException.notFound("Word " + id + " not found");
        }
        badWordRepository.deleteById(id);
        filter.reload();
    }

    private static BadWordResponse toResponse(BadWord w) {
        return new BadWordResponse(w.getId(), w.getWord(), w.getLanguage());
    }
}
