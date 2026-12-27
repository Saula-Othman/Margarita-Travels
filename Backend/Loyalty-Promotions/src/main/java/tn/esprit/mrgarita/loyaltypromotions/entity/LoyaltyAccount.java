package tn.esprit.mrgarita.loyaltypromotions.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Points balance of one user. The id is the userId from the User service
 * (no foreign key across services).
 */
@Entity
@Table(name = "loyalty_account")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoyaltyAccount {

    @Id
    @Column(length = 64)
    private String userId;

    @Column(nullable = false)
    private long points;

    private Instant updatedAt;

    /** Optimistic locking: two concurrent updates cannot overwrite each other. */
    @Version
    private Long version;

    public void addPoints(long earned) {
        this.points += earned;
        this.updatedAt = Instant.now();
    }

    /** The balance never goes below 0. */
    public void removePoints(long removed) {
        this.points = Math.max(0, this.points - removed);
        this.updatedAt = Instant.now();
    }
}
