package tn.esprit.mrgarita.margeritacataloge.controller;

import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
import tn.esprit.mrgarita.margeritacataloge.dto.DestinationRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.DestinationResponse;
import tn.esprit.mrgarita.margeritacataloge.service.DestinationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/destinations")
@RequiredArgsConstructor
public class DestinationController {

    private final DestinationService destinationService;

    @GetMapping
    public List<DestinationResponse> list() {
        return destinationService.findAll();
    }

    @GetMapping("/{id}")
    public DestinationResponse get(@PathVariable Long id) {
        return destinationService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DestinationResponse create(@Valid @RequestBody DestinationRequest request, Authentication user) {
        return destinationService.create(request, CurrentUser.from(user));
    }

    @PutMapping("/{id}")
    public DestinationResponse update(@PathVariable Long id, @Valid @RequestBody DestinationRequest request,
                                      Authentication user) {
        return destinationService.update(id, request, CurrentUser.from(user));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication user) {
        destinationService.delete(id, CurrentUser.from(user));
    }
}
