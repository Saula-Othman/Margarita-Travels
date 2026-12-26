package tn.esprit.mrgarita.loyaltypromotions.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "promo_code")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PromoCode {

    /** Stored in upper case, for example SUMMER26. */
    @Id
    @Column(length = 32)
    private String code;

    /** Discount in percent, 1 to 100. */
    @Column(nullable = false)
    private int discountPct;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean active;

    /** Creation date, used to list the newest codes first. Null for old rows. */
    private Instant createdAt;

    public boolean isExpired(Instant now) {
        return !expiresAt.isAfter(now);
    }
}
