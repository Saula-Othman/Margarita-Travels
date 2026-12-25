package tn.esprit.mrgarita.reviews.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.mrgarita.reviews.config.CurrentUser;
import tn.esprit.mrgarita.reviews.dto.ReplyRequest;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;
import tn.esprit.mrgarita.reviews.service.ReplyService;
import tn.esprit.mrgarita.reviews.service.ai.AiReplyAgent;

/** The agency reply under a review (AGENT, ADMIN). */
@RestController
@RequestMapping("/reviews/{id}/reply")
@RequiredArgsConstructor
@Tag(name = "Agency reply")
public class ReplyController {

    private final ReplyService replyService;
    private final AiReplyAgent aiReplyAgent;

    @PostMapping
    @Operation(summary = "Write the reply of the agency")
    public ReviewResponse create(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                 @Valid @RequestBody ReplyRequest request) {
        return replyService.reply(CurrentUser.from(jwt), id, request.content());
    }

    @PutMapping
    @Operation(summary = "Edit the reply (an AI reply becomes an AGENT reply)")
    public ReviewResponse update(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
                                 @Valid @RequestBody ReplyRequest request) {
        return replyService.reply(CurrentUser.from(jwt), id, request.content());
    }

    @DeleteMapping
    @Operation(summary = "Delete the reply")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        replyService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/ai")
    @Operation(summary = "Ask the Gemini agent to answer this review again")
    public ReviewResponse ai(@PathVariable Long id) {
        return aiReplyAgent.replyNow(id);
    }
}
