package tn.esprit.mrgarita.reviews.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * "This client travelled on this offer": written when Booking sends booking.completed.
 * A client can review an offer only with one of these rows.
 */
@Entity
@Table(name = "review_eligibilities",
        uniqueConstraints = @UniqueConstraint(name = "uk_eligibility_booking_offer", columnNames = {"booking_id", "offer_id"}))
@Getter
@Setter
@NoArgsConstructor
public class ReviewEligibility {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Keycloak ID of the client (claim "sub"). No foreign key: User is another service. */
    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Column(name = "offer_id", nullable = false)
    private Long offerId;

    @Column(name = "booking_id", nullable = false, length = 36)
    private String bookingId;

    /** eventId of the booking.completed message, kept for the logs. */
    @Column(name = "event_id", length = 64)
    private String eventId;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    public ReviewEligibility(String userId, Long offerId, String bookingId, String eventId, Instant completedAt) {
        this.userId = userId;
        this.offerId = offerId;
        this.bookingId = bookingId;
        this.eventId = eventId;
        this.completedAt = completedAt;
    }
}
