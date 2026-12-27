package tn.esprit.mrgarita.reclamation.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import tn.esprit.mrgarita.reclamation.exception.RegleReclamationException;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(indexes = {
        @Index(columnList = "client_id,date_creation"), @Index(columnList = "booking_id"),
        @Index(columnList = "statut"), @Index(columnList = "priorite")
})
public class Reclamation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String sujet;

    @Column(nullable = false, length = 5000)
    private String description;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private Instant dateCreation;

    @Column(nullable = false)
    private Instant dateModification;

    private Instant dateResolution;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutReclamation statut = StatutReclamation.EN_ATTENTE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priorite priorite = Priorite.MOYENNE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Categorie categorie;

    @Column(name = "client_id", nullable = false, updatable = false)
    private String clientId;

    @Column(name = "booking_id", length = 36)
    private String bookingId;

    @OneToMany(mappedBy = "reclamation", cascade = CascadeType.REMOVE)
    private List<Reponse> reponses = new ArrayList<>();

    public Reclamation(String clientId, String sujet, String description,
                       Categorie categorie, String bookingId, Instant maintenant) {
        this.clientId = clientId;
        this.dateCreation = maintenant;
        modifier(sujet, description, categorie, bookingId, maintenant);
    }

    public void modifier(String sujet, String description, Categorie categorie, String bookingId, Instant maintenant) {
        this.sujet = sujet;
        this.description = description;
        this.categorie = categorie;
        this.bookingId = bookingId;
        this.dateModification = maintenant;
    }

    public void changerStatut(StatutReclamation suivant, Instant maintenant) {
        if (suivant == statut) {
            return;
        }
        if (!statut.peutEvoluerVers(suivant)) {
            throw new RegleReclamationException("Transition de statut interdite.");
        }
        statut = suivant;
        dateModification = maintenant;
        if (suivant == StatutReclamation.RESOLUE) {
            dateResolution = maintenant;
        }
    }

    public void changerPriorite(Priorite priorite, Instant maintenant) {
        this.priorite = priorite;
        this.dateModification = maintenant;
    }

    public Reponse ajouterReponse(String auteurId, String message, Instant maintenant) {
        if (statut.estCloturee()) {
            throw new RegleReclamationException("La réclamation est clôturée.");
        }
        dateModification = maintenant;
        var reponse = new Reponse(this, auteurId, message, maintenant);
        reponses.add(reponse);
        return reponse;
    }
}
