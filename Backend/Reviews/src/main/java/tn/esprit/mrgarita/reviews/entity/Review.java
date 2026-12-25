package tn.esprit.mrgarita.reviews.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** A review of an offer. One review per client and per offer. */
@Entity
@Table(name = "reviews",
        uniqueConstraints = @UniqueConstraint(name = "uk_review_user_offer", columnNames = {"user_id", "offer_id"}),
        indexes = @Index(name = "idx_review_offer", columnList = "offer_id"))
@Getter
@Setter
@NoArgsConstructor
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Keycloak ID of the author (claim "sub"). No foreign key: User is another service. */
    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    /** ID of the offer in Cataloge. No foreign key: Cataloge is another service. */
    @Column(name = "offer_id", nullable = false)
    private Long offerId;

    /** The finished trip that allowed this review (OneToOne, owner side). */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "eligibility_id", unique = true)
    private ReviewEligibility eligibility;

    @Column(nullable = false)
    private int rating;

    @Column(name = "comment_text", length = 1000)
    private String comment;

    /** en, fr or ar, detected by LibreTranslate. Null when unknown. */
    @Column(name = "original_language", length = 2)
    private String originalLanguage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ReviewStatus status = ReviewStatus.VISIBLE;

    @OneToMany(mappedBy = "review", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReviewCriterionRating> criterionRatings = new ArrayList<>();

    @OneToMany(mappedBy = "review", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReviewReport> reports = new ArrayList<>();

    @OneToMany(mappedBy = "review", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReviewTranslation> translations = new ArrayList<>();

    @OneToOne(mappedBy = "review", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private AgencyReply reply;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    /** Keeps both sides of the relation in sync. */
    public void setReply(AgencyReply reply) {
        if (reply != null) {
            reply.setReview(this);
        }
        this.reply = reply;
    }
}
