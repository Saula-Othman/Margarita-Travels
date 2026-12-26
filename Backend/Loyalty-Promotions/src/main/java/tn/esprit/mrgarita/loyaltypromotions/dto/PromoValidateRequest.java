package tn.esprit.mrgarita.loyaltypromotions.dto;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /promos/validate. */
public record PromoValidateRequest(@NotBlank String code) {
}
