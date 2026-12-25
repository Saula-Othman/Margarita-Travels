package tn.esprit.mrgarita.reviews.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.mrgarita.reviews.dto.PageResponse;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;
import tn.esprit.mrgarita.reviews.dto.ReviewStatsResponse;
import tn.esprit.mrgarita.reviews.service.ReviewQueryService;

/** Public: the reviews of an offer, as the gateway allows (GET /reviews/offers/**). */
@RestController
@RequestMapping("/offers/{offerId}/reviews")
@RequiredArgsConstructor
@Tag(name = "Reviews of an offer (public)")
@SecurityRequirements
public class OfferReviewController {

    private final ReviewQueryService queryService;

    @GetMapping
    @Operation(summary = "Visible reviews of an offer, by page")
    public PageResponse<ReviewResponse> list(
            @PathVariable Long offerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "recent, best or worst") @RequestParam(defaultValue = "recent") String sort,
            @Parameter(description = "only this number of stars") @RequestParam(required = false) Integer rating,
            @Parameter(description = "en, fr or ar") @RequestParam(required = false) String lang) {
        return queryService.findByOffer(offerId, page, size, sort, rating, lang);
    }

    @GetMapping("/stats")
    @Operation(summary = "Average, number of reviews, stars and average by criterion")
    public ReviewStatsResponse stats(@PathVariable Long offerId) {
        return queryService.stats(offerId);
    }
}
