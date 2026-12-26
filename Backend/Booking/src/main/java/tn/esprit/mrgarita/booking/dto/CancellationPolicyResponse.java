package tn.esprit.mrgarita.booking.dto;

public record CancellationPolicyResponse(
        String id,
        Integer deadlineHours,
        Integer refundPercent
) {
}
