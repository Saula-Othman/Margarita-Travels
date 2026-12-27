package tn.esprit.mrgarita.margeritacataloge.controller;

import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
import tn.esprit.mrgarita.margeritacataloge.dto.AvailabilityResponse;
import tn.esprit.mrgarita.margeritacataloge.dto.SeatsRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.TransportationRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.TransportationResponse;
import tn.esprit.mrgarita.margeritacataloge.entity.TransportMode;
import tn.esprit.mrgarita.margeritacataloge.service.TransportationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/transportations")
@RequiredArgsConstructor
public class TransportationController {

    private final TransportationService transportationService;

    @GetMapping
    public List<TransportationResponse> search(@RequestParam(required = false) TransportMode mode,
                                               @RequestParam(required = false) Long departureId,
                                               @RequestParam(required = false) Long arrivalId,
                                               @RequestParam(required = false) Instant departureAfter,
                                               @RequestParam(required = false) BigDecimal minPrice,
                                               @RequestParam(required = false) BigDecimal maxPrice,
                                               @RequestParam(required = false) Boolean available) {
        return transportationService.search(mode, departureId, arrivalId, departureAfter, minPrice, maxPrice,
                available);
    }

    @GetMapping("/{id}")
    public TransportationResponse get(@PathVariable Long id) {
        return transportationService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransportationResponse create(@Valid @RequestBody TransportationRequest request, Authentication user) {
        return transportationService.create(request, CurrentUser.from(user));
    }

    @PutMapping("/{id}")
    public TransportationResponse update(@PathVariable Long id, @Valid @RequestBody TransportationRequest request,
                                         Authentication user) {
        return transportationService.update(id, request, CurrentUser.from(user));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication user) {
        transportationService.delete(id, CurrentUser.from(user));
    }

    @GetMapping("/{id}/availability")
    public AvailabilityResponse availability(@PathVariable Long id, @RequestParam(defaultValue = "1") int seats) {
        return transportationService.checkAvailability(id, seats);
    }

    @PatchMapping("/{id}/reserve")
    public TransportationResponse reserve(@PathVariable Long id, @Valid @RequestBody SeatsRequest request) {
        return transportationService.reserveSeats(id, request.seats());
    }

    @PatchMapping("/{id}/release")
    public TransportationResponse release(@PathVariable Long id, @Valid @RequestBody SeatsRequest request) {
        return transportationService.releaseSeats(id, request.seats());
    }
}
