package tn.esprit.mrgarita.reviews.service.moderation;

import tn.esprit.mrgarita.reviews.dto.BadWordRequest;
import tn.esprit.mrgarita.reviews.dto.BadWordResponse;
import tn.esprit.mrgarita.reviews.entity.WordLanguage;

import java.util.List;

public interface BadWordService {

    List<BadWordResponse> findAll();

    BadWordResponse add(BadWordRequest request);

    /** Used at the first start: no error when the word is already there. */
    void addIfMissing(String word, WordLanguage language);

    void delete(Long id);
}
