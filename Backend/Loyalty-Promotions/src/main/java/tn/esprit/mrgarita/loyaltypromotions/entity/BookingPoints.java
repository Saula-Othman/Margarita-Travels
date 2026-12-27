package tn.esprit.mrgarita.loyaltypromotions.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Points earned by one booking. Kept so they can be taken back when the
 * booking is cancelled.
 */
@Entity
@Table(name = "booking_points")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingPoints {

    @Id
    @Column(length = 64)
    private String bookingId;

    @Column(nullable = false, length = 64)
    private String userId;

    /** Points earned by the payment, before any cancellation. */
    @Column(nullable = false)
    private long points;

    /** Null while the booking is not cancelled. */
    private Integer refundPercent;

    /** Points to take back, rounded down: 25 points refunded at 50% take back 12. */
    public long pointsToRemove() {
        return refundPercent == null ? 0 : points * refundPercent / 100;
    }
}
