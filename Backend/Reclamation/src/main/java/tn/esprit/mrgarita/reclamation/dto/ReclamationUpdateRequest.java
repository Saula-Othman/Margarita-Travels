package tn.esprit.mrgarita.reclamation.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.*;
import tn.esprit.mrgarita.reclamation.entity.Categorie;

@JsonIgnoreProperties({"id", "clientId", "statut", "priorite", "reponses"})
public record ReclamationUpdateRequest(@NotBlank @Size(max = 150) String sujet,
                                       @NotBlank @Size(max = 5000) String description,
                                       @NotNull Categorie categorie,
                                       @Pattern(regexp = "[0-9a-fA-F-]{36}") String bookingId) {
}
