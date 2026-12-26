package tn.esprit.mrgarita.reclamation.dto;

import jakarta.validation.constraints.NotNull;
import tn.esprit.mrgarita.reclamation.entity.StatutReclamation;

public record StatutUpdateRequest(@NotNull StatutReclamation statut) {
}
