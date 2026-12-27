package tn.esprit.mrgarita.reclamation.dto;

import java.time.Instant;

public record ReponseResponse(long id, String message, Instant dateReponse, String auteurId) {
}
