package tn.esprit.mrgarita.reclamation.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reponse {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 5000)
    private String message;

    @Column(nullable = false, updatable = false)
    private Instant dateReponse;

    @Column(nullable = false, updatable = false)
    private String auteurId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reclamation_id", nullable = false, updatable = false)
    private Reclamation reclamation;

    Reponse(Reclamation reclamation, String auteurId, String message, Instant dateReponse) {
        this.reclamation = reclamation;
        this.auteurId = auteurId;
        this.message = message;
        this.dateReponse = dateReponse;
    }
}
