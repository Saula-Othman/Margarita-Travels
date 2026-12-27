package tn.esprit.mrgarita.reclamation.dto;

import jakarta.validation.constraints.NotNull;
import tn.esprit.mrgarita.reclamation.entity.Priorite;

public record PrioriteUpdateRequest(@NotNull Priorite priorite) {
}
