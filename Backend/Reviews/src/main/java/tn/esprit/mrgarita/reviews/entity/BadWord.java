package tn.esprit.mrgarita.reviews.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A forbidden word, stored already normalized (see TextNormalizer). */
@Entity
@Table(name = "bad_words")
@Getter
@Setter
@NoArgsConstructor
public class BadWord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String word;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private WordLanguage language;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public BadWord(String word, WordLanguage language) {
        this.word = word;
        this.language = language;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
