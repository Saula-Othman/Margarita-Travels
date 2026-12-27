package tn.esprit.mrgarita.reviews.service;

import tn.esprit.mrgarita.reviews.dto.CriterionRequest;
import tn.esprit.mrgarita.reviews.dto.CriterionResponse;

import java.util.List;

public interface CriterionService {

    List<CriterionResponse> findActive();

    CriterionResponse create(CriterionRequest request);

    void createIfMissing(String name);

    /** The criterion is disabled, not deleted: the scores already given stay in the statistics. */
    void disable(Long id);
}
