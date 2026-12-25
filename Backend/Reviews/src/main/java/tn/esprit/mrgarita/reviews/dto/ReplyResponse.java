package tn.esprit.mrgarita.reviews.dto;

import tn.esprit.mrgarita.reviews.entity.ReplyAuthor;

import java.time.Instant;

public record ReplyResponse(ReplyAuthor authorType, String agentId, String content, String language,
                            Instant createdAt, Instant updatedAt) {
}
