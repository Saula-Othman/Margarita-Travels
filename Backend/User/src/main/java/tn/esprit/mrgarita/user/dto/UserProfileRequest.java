package tn.esprit.mrgarita.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** What a user can edit. No userId and no email: they come from the token. */
public record UserProfileRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @Pattern(regexp = "^\\+?[0-9 ]{8,20}$", message = "must be a valid phone number") String phone,
        @Size(max = 255) String address) {
}
