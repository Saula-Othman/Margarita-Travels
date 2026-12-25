package tn.esprit.mrgarita.reviews.service.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tn.esprit.mrgarita.reviews.dto.ReviewResponse;
import tn.esprit.mrgarita.reviews.exception.ApiException;
import tn.esprit.mrgarita.reviews.messaging.ReviewCreatedEvent;
import tn.esprit.mrgarita.reviews.service.ReplyService;

import java.util.Optional;

/**
 * The agent that answers reviews with Gemini. It runs in the background after each new review,
 * and its reply is published at once. An agent can ask for a new AI reply with POST /reviews/{id}/reply/ai.
 */
@Slf4j
@Component
public class AiReplyAgent {

    private final ReplyGenerator generator;
    private final ReplyService replyService;
    private final boolean enabled;

    public AiReplyAgent(ReplyGenerator generator, ReplyService replyService,
                        @Value("${reviews.ai-reply.enabled:true}") boolean enabled) {
        this.generator = generator;
        this.replyService = replyService;
        this.enabled = enabled;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReviewCreated(ReviewCreatedEvent event) {
        if (!enabled) {
            return;
        }
        try {
            write(event, false).ifPresentOrElse(
                    r -> log.info("Gemini answered review {}", event.reviewId()),
                    () -> log.info("No AI reply for review {}: an agent can answer it", event.reviewId()));
        } catch (RuntimeException ex) {
            log.warn("AI reply failed for review {}: {}", event.reviewId(), ex.getMessage());
        }
    }

    /** Asked by an agent: replaces the reply, even one written by a human. */
    public ReviewResponse replyNow(Long reviewId) {
        ReviewCreatedEvent input = replyService.aiInput(reviewId);
        return write(input, true).orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "The AI agent could not answer now. Try again later or write the reply yourself."));
    }

    private Optional<ReviewResponse> write(ReviewCreatedEvent review, boolean replaceAgentReply) {
        String language = review.language() != null ? review.language() : "fr";
        return generator.generate(ReplyPrompt.INSTRUCTIONS,
                        ReplyPrompt.message(review.rating(), review.comment(), review.criteria(), language))
                .flatMap(text -> replyService.saveAiReply(review.reviewId(), text, language, replaceAgentReply));
    }
}
