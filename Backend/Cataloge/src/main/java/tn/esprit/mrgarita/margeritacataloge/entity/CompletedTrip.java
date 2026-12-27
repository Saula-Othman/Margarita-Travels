package tn.esprit.mrgarita.margeritacataloge.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A finished trip that is already counted. RabbitMQ can send the same message twice. */
@Entity
@Table(name = "completed_trip", uniqueConstraints = @UniqueConstraint(columnNames = {"booking_id", "offer_id"}))
@Getter
@NoArgsConstructor
public class CompletedTrip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** ID in Booking. No foreign key: it is another service. */
    @Column(name = "booking_id", nullable = false, length = 36)
    private String bookingId;

    @Column(name = "offer_id", nullable = false)
    private Long offerId;

    public CompletedTrip(String bookingId, Long offerId) {
        this.bookingId = bookingId;
        this.offerId = offerId;
    }
}
