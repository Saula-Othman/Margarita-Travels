package tn.esprit.mrgarita.reclamation.dto;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import tn.esprit.mrgarita.reclamation.entity.Categorie;

import static org.assertj.core.api.Assertions.assertThat;

class ReclamationValidationTest {
    @Test
    void refuseSujetVideDescriptionTropLongueCategorieAbsenteEtReservationInvalide() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var demande = new ReclamationRequest(" ", "x".repeat(5001), null, "17");
            assertThat(factory.getValidator().validate(demande))
                    .extracting(violation -> violation.getPropertyPath().toString())
                    .containsExactlyInAnyOrder("sujet", "description", "categorie", "bookingId");
        }
    }

    @Test
    void accepteUneDemandeSansReservation() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(
                    new ReclamationRequest("Sujet", "Description", Categorie.SERVICE, null))).isEmpty();
        }
    }
}
