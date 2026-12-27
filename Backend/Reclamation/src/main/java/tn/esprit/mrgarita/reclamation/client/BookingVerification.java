package tn.esprit.mrgarita.reclamation.client;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class BookingVerification {
    private final BookingClient client;

    public BookingVerification(BookingClient client) {
        this.client = client;
    }

    /** Le userId de Booking est le claim "sub" de Keycloak, comme dans toute l'équipe. */
    public void verifier(String bookingId, Jwt jwt) {
        if (bookingId == null) {
            return;
        }

        BookingClient.BookingDetails details;
        try {
            details = client.lire(bookingId, "Bearer " + jwt.getTokenValue());
        } catch (FeignException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Réservation introuvable.");
        } catch (FeignException.Forbidden exception) {
            throw new AccessDeniedException("Accès à la réservation refusé.");
        } catch (FeignException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Booking est indisponible.");
        }

        if (details == null || !bookingId.equals(details.id()) || details.userId() == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Réponse Booking incomplète.");
        }
        if (!details.userId().equals(jwt.getSubject())) {
            throw new AccessDeniedException("Cette réservation ne vous appartient pas.");
        }
    }
}
