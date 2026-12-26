package tn.esprit.mrgarita.reclamation.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tn.esprit.mrgarita.reclamation.entity.*;

public record FiltreReclamation(StatutReclamation statut, Priorite priorite, Categorie categorie,
                                @Size(max = 150) String sujet, @Positive Long bookingId) {
}
