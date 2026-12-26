package tn.esprit.mrgarita.reclamation.repository;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;
import tn.esprit.mrgarita.reclamation.dto.FiltreReclamation;
import tn.esprit.mrgarita.reclamation.entity.Reclamation;
import tn.esprit.mrgarita.reclamation.entity.StatutReclamation;

public final class ReclamationSpecifications {
    private ReclamationSpecifications() {
    }

    public static Specification<Reclamation> filtrer(FiltreReclamation filtre, String client, boolean urgentes) {
        return (root, query, builder) -> {
            var conditions = new ArrayList<Predicate>();
            if (client != null) {
                conditions.add(builder.equal(root.get("clientId"), client));
            }
            if (filtre.statut() != null) {
                conditions.add(builder.equal(root.get("statut"), filtre.statut()));
            }
            if (filtre.priorite() != null) {
                conditions.add(builder.equal(root.get("priorite"), filtre.priorite()));
            }
            if (filtre.categorie() != null) {
                conditions.add(builder.equal(root.get("categorie"), filtre.categorie()));
            }
            if (filtre.bookingId() != null) {
                conditions.add(builder.equal(root.get("bookingId"), filtre.bookingId()));
            }
            if (filtre.sujet() != null && !filtre.sujet().isBlank()) {
                String recherche = filtre.sujet().strip().toLowerCase(Locale.ROOT)
                        .replace("!", "!!").replace("%", "!%").replace("_", "!_");
                conditions.add(builder.like(builder.lower(root.get("sujet")), "%" + recherche + "%", '!'));
            }
            if (urgentes) {
                conditions.add(root.get("statut").in(
                        StatutReclamation.EN_ATTENTE, StatutReclamation.EN_COURS));
            }
            return builder.and(conditions.toArray(Predicate[]::new));
        };
    }
}
