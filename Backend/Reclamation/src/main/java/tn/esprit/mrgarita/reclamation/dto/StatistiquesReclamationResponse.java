package tn.esprit.mrgarita.reclamation.dto;

import java.util.Map;
import tn.esprit.mrgarita.reclamation.entity.StatutReclamation;

public record StatistiquesReclamationResponse(long total, Map<StatutReclamation, Long> parStatut) {
}
