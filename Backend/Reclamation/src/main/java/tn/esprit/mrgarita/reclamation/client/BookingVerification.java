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

    public void verifier(Long bookingId, Jwt jwt) {
        if (bookingId == null) {
            return;
        }

        Object utilisateur = jwt.getClaim("user_id");
        if (utilisateur == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Le lien entre le compte Keycloak et Booking n'est pas configuré.");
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
        if (!details.userId().toString().equals(utilisateur.toString())) {
            throw new AccessDeniedException("Cette réservation ne vous appartient pas.");
        }
    }
}
