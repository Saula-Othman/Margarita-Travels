package tn.esprit.mrgarita.reviews.dto;

import java.util.List;
import java.util.Map;

/**
 * @param distribution number of reviews for each star value, from 5 to 1
 */
public record ReviewStatsResponse(Long offerId, double average, long count, Map<Integer, Long> distribution,
                                  List<CriterionAverage> criteria) {

    public record CriterionAverage(Long criterionId, String name, double average) {
    }
}
