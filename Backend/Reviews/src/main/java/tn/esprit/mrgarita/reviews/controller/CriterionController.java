package tn.esprit.mrgarita.reviews.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.mrgarita.reviews.dto.CriterionRequest;
import tn.esprit.mrgarita.reviews.dto.CriterionResponse;
import tn.esprit.mrgarita.reviews.service.CriterionService;

import java.util.List;

@RestController
@RequestMapping("/criteria")
@RequiredArgsConstructor
@Tag(name = "Rating criteria")
public class CriterionController {

    private final CriterionService criterionService;

    @GetMapping
    @Operation(summary = "Active criteria (signed-in users)")
    public List<CriterionResponse> list() {
        return criterionService.findActive();
    }

    @PostMapping
    @Operation(summary = "Add a criterion (ADMIN)")
    public ResponseEntity<CriterionResponse> create(@Valid @RequestBody CriterionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(criterionService.create(request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Disable a criterion; its old scores stay (ADMIN)")
    public ResponseEntity<Void> disable(@PathVariable Long id) {
        criterionService.disable(id);
        return ResponseEntity.noContent().build();
    }
}
