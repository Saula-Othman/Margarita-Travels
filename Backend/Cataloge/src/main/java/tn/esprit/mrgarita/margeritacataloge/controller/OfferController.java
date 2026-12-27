package tn.esprit.mrgarita.margeritacataloge.controller;

import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
import tn.esprit.mrgarita.margeritacataloge.dto.AvailabilityResponse;
import tn.esprit.mrgarita.margeritacataloge.dto.SeatsRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferResponse;
import tn.esprit.mrgarita.margeritacataloge.entity.OfferSort;
import tn.esprit.mrgarita.margeritacataloge.entity.OfferType;
import tn.esprit.mrgarita.margeritacataloge.service.OfferRatingService;
import tn.esprit.mrgarita.margeritacataloge.service.OfferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/offers")
@RequiredArgsConstructor
public class OfferController {

    private final OfferService offerService;
    private final OfferRatingService offerRatingService;

    @GetMapping
    public List<OfferResponse> search(@RequestParam(required = false) String q,
                                      @RequestParam(required = false) OfferType type,
                                      @RequestParam(required = false) Long destinationId,
                                      @RequestParam(required = false) BigDecimal minPrice,
                                      @RequestParam(required = false) BigDecimal maxPrice,
                                      @RequestParam(required = false) Boolean available,
                                      @RequestParam(required = false) OfferSort sort) {
        return offerService.search(q, type, destinationId, minPrice, maxPrice, available, sort);
    }

    @GetMapping("/{id}")
    public OfferResponse get(@PathVariable Long id) {
        offerRatingService.refreshRatingIfPossible(id);
        return offerService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OfferResponse create(@Valid @RequestBody OfferRequest request, Authentication user) {
        return offerService.create(request, CurrentUser.from(user));
    }

    @PutMapping("/{id}")
    public OfferResponse update(@PathVariable Long id, @Valid @RequestBody OfferRequest request,
                                Authentication user) {
        return offerService.update(id, request, CurrentUser.from(user));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication user) {
        offerService.delete(id, CurrentUser.from(user));
    }

    @GetMapping("/{id}/availability")
    public AvailabilityResponse availability(@PathVariable Long id, @RequestParam(defaultValue = "1") int seats) {
        return offerService.checkAvailability(id, seats);
    }

    @PatchMapping("/{id}/reserve")
    public OfferResponse reserve(@PathVariable Long id, @Valid @RequestBody SeatsRequest request) {
        return offerService.reserveSeats(id, request.seats());
    }

    @PatchMapping("/{id}/release")
    public OfferResponse release(@PathVariable Long id, @Valid @RequestBody SeatsRequest request) {
        return offerService.releaseSeats(id, request.seats());
    }
}
