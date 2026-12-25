package tn.esprit.mrgarita.reviews.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A review translated into one language, made once by LibreTranslate and then reused. */
@Entity
@Table(name = "review_translations",
        uniqueConstraints = @UniqueConstraint(name = "uk_translation_review_language", columnNames = {"review_id", "language"}))
@Getter
@Setter
@NoArgsConstructor
public class ReviewTranslation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id", nullable = false)
    private Review review;

    @Column(nullable = false, length = 2)
    private String language;

    @Column(name = "comment_text", length = 2000)
    private String comment;

    /** The agency reply translated too, when there is one. */
    @Column(name = "reply_text", length = 2000)
    private String reply;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
