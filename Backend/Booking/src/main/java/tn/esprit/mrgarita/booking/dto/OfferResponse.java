package tn.esprit.mrgarita.booking.dto;

import java.math.BigDecimal;

public record OfferResponse(
        String id,
        String name,
        BigDecimal price,
        boolean available
) {
}
