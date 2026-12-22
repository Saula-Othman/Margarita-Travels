package tn.esprit.mrgarita.payment.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.payment.exception.ApiException;

@Component
@RequiredArgsConstructor
class PaymentIdentity {
    private final JwtDecoder decoder;

    long owner(String header) {
        if (header == null || !header.startsWith("Bearer ") || header.substring(7).isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Missing bearer token");
        }
        Jwt jwt;
        try {
            jwt = decoder.decode(header.substring(7));
        } catch (JwtException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid bearer token");
        }
        if (!"margarita-app".equals(jwt.getClaimAsString("azp")) ||
                !"Bearer".equals(jwt.getClaimAsString("typ")) || jwt.getExpiresAt() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Expected application access token");
        }
        long owner;
        try {
            owner = Long.parseLong(String.valueOf(jwt.getClaims().get("userId")));
        } catch (NumberFormatException ex) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Account not linked");
        }
        if (owner <= 0) throw new ApiException(HttpStatus.FORBIDDEN, "Account not linked");
        return owner;
    }
}
