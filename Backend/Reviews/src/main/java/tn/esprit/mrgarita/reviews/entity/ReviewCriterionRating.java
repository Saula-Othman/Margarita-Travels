package tn.esprit.mrgarita.reviews.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Join table of the many-to-many relation between Review and Criterion, with the score given.
 * A criterion is scored once per review.
 */
@Entity
@Table(name = "review_criterion_ratings",
        uniqueConstraints = @UniqueConstraint(name = "uk_rating_review_criterion", columnNames = {"review_id", "criterion_id"}))
@Getter
@Setter
@NoArgsConstructor
public class ReviewCriterionRating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id", nullable = false)
    private Review review;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "criterion_id", nullable = false)
    private Criterion criterion;

    @Column(nullable = false)
    private int score;

    public ReviewCriterionRating(Review review, Criterion criterion, int score) {
        this.review = review;
        this.criterion = criterion;
        this.score = score;
    }
}
