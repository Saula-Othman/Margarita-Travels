package tn.esprit.mrgarita.reviews.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.mrgarita.reviews.config.CurrentUser;
import tn.esprit.mrgarita.reviews.dto.EligibleOfferResponse;
import tn.esprit.mrgarita.reviews.dto.PageResponse;
import tn.esprit.mrgarita.reviews.dto.ReportRequest;
import tn.esprit.mrgarita.reviews.dto.ReviewRequest;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;
import tn.esprit.mrgarita.reviews.dto.StatusRequest;
import tn.esprit.mrgarita.reviews.entity.ReviewStatus;
import tn.esprit.mrgarita.reviews.service.ReportService;
import tn.esprit.mrgarita.reviews.service.ReviewQueryService;
import tn.esprit.mrgarita.reviews.service.ReviewService;
import tn.esprit.mrgarita.reviews.service.translation.TranslationService;

import java.util.List;

/** Who can call what is defined in SecurityConfig; owner checks are in the services. */
@RestController
@RequestMapping("/reviews")
@RequiredArgsConstructor
@Tag(name = "Reviews")
public class ReviewController {

    private final ReviewService reviewService;
    private final ReviewQueryService queryService;
    private final ReportService reportService;

    @PostMapping
    @Operation(summary = "Add a review (CLIENT, after a completed trip)")
    public ResponseEntity<ReviewResponse> create(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
                                                 @Valid @RequestBody ReviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.create(CurrentUser.from(jwt), request));
    }

    @GetMapping("/me")
    @Operation(summary = "My reviews (CLIENT)")
    public List<ReviewResponse> mine(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
                                     @RequestParam(required = false) String lang) {
        return reviewService.findMine(CurrentUser.from(jwt),
                TranslationService.checkLanguage(lang));
    }

    @GetMapping("/me/eligible")
    @Operation(summary = "Offers I travelled on and can still review (CLIENT)")
    public List<EligibleOfferResponse> eligible(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return reviewService.findEligible(CurrentUser.from(jwt));
    }

    @GetMapping
    @Operation(summary = "All reviews, for moderation (AGENT, ADMIN)")
    public PageResponse<ReviewResponse> all(@RequestParam(required = false) ReviewStatus status,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return queryService.findAll(status, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "One review, translated with ?lang=en|fr|ar")
    public ReviewResponse get(@PathVariable Long id, @RequestParam(required = false) String lang) {
        return queryService.findById(id, lang);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edit my review (author only)")
    public ReviewResponse update(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                 @Valid @RequestBody ReviewRequest request) {
        return reviewService.update(CurrentUser.from(jwt), id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a review (author, AGENT, ADMIN)")
    public ResponseEntity<Void> delete(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
                                       @PathVariable Long id) {
        reviewService.delete(CurrentUser.from(jwt), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/report")
    @Operation(summary = "Report a review (any signed-in user)")
    public ResponseEntity<ReviewResponse> report(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
                                                 @PathVariable Long id, @Valid @RequestBody ReportRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reportService.report(CurrentUser.from(jwt), id, request.reason()));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Show (VISIBLE) or hide (HIDDEN) a review (AGENT, ADMIN)")
    public ReviewResponse status(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        return reportService.changeStatus(id, request.status());
    }
}
