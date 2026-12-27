package tn.esprit.mrgarita.reviews.dto;


import java.time.Instant;

public record ReplyResponse(String agentId, String content, String language,
                            Instant createdAt, Instant updatedAt) {
}
