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
import tn.esprit.mrgarita.reviews.dto.BadWordRequest;
import tn.esprit.mrgarita.reviews.dto.BadWordResponse;
import tn.esprit.mrgarita.reviews.service.moderation.BadWordService;

import java.util.List;

/** The list of forbidden words (ADMIN). */
@RestController
@RequestMapping("/bad-words")
@RequiredArgsConstructor
@Tag(name = "Forbidden words (ADMIN)")
public class BadWordController {

    private final BadWordService badWordService;

    @GetMapping
    @Operation(summary = "List the forbidden words")
    public List<BadWordResponse> list() {
        return badWordService.findAll();
    }

    @PostMapping
    @Operation(summary = "Add a word (stored lower case, without accents)")
    public ResponseEntity<BadWordResponse> add(@Valid @RequestBody BadWordRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(badWordService.add(request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove a word")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        badWordService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
