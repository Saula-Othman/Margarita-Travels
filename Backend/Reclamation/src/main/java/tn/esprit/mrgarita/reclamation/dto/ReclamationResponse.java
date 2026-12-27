package tn.esprit.mrgarita.reclamation.dto;

import java.time.Instant;
import tn.esprit.mrgarita.reclamation.entity.*;

public record ReclamationResponse(long id, String sujet, String description,
                                  Instant dateCreation, Instant dateModification, Instant dateResolution,
                                  StatutReclamation statut, Priorite priorite, Categorie categorie,
                                  String clientId, String bookingId) {
}
