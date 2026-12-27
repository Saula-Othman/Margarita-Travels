package tn.esprit.mrgarita.reclamation.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties({"id", "auteurId", "dateReponse"})
public record ReponseRequest(@NotBlank @Size(max = 5000) String message) {
}
