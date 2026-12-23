package tn.esprit.mrgarita.margeritacataloge.controller;

import tn.esprit.mrgarita.margeritacataloge.dto.AvailabilityResponse;
import tn.esprit.mrgarita.margeritacataloge.dto.SeatsRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferResponse;
import tn.esprit.mrgarita.margeritacataloge.entity.OfferType;
import tn.esprit.mrgarita.margeritacataloge.service.OfferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/offers")
@RequiredArgsConstructor
public class OfferController {

    private final OfferService offerService;

    @GetMapping
    public List<OfferResponse> search(@RequestParam(required = false) String q,
                                      @RequestParam(required = false) OfferType type,
                                      @RequestParam(required = false) Long destinationId,
                                      @RequestParam(required = false) BigDecimal minPrice,
                                      @RequestParam(required = false) BigDecimal maxPrice,
                                      @RequestParam(required = false) Boolean available) {
        return offerService.search(q, type, destinationId, minPrice, maxPrice, available);
    }

    @GetMapping("/{id}")
    public OfferResponse get(@PathVariable Long id) {
        return offerService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OfferResponse create(@Valid @RequestBody OfferRequest request) {
        return offerService.create(request);
    }

    @PutMapping("/{id}")
    public OfferResponse update(@PathVariable Long id, @Valid @RequestBody OfferRequest request) {
        return offerService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        offerService.delete(id);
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
