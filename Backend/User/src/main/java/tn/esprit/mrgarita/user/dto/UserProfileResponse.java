package tn.esprit.mrgarita.user.dto;

import java.time.Instant;

public record UserProfileResponse(
        Long id,
        String userId,
        String email,
        String firstName,
        String lastName,
        String phone,
        String address,
        Instant createdAt) {
}
