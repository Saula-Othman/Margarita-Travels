package tn.esprit.mrgarita.reclamation.client;

import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingVerificationTest {
    private static final String RESERVATION = "e6ec599a-693a-423c-b52d-5d29f5d645b5";

    private final BookingClient booking = mock(BookingClient.class);
    private final BookingVerification verification = new BookingVerification(booking);

    @Test
    void verifieLeProprietaireAvecLeSubDuJwt() {
        when(booking.lire(RESERVATION, "Bearer token"))
                .thenReturn(new BookingClient.BookingDetails(RESERVATION, "client-keycloak"));
        assertDoesNotThrow(() -> verification.verifier(RESERVATION, token().build()));
        verify(booking).lire(RESERVATION, "Bearer token");
    }

    @Test
    void refuseUneReservationDUnAutreClient() {
        when(booking.lire(RESERVATION, "Bearer token"))
                .thenReturn(new BookingClient.BookingDetails(RESERVATION, "autre-client"));
        assertThrows(AccessDeniedException.class, () -> verification.verifier(RESERVATION, token().build()));
    }

    @Test
    void repond503SiBookingEstArreteEtNAppellePersonneSansReservation() {
        var panne = mock(FeignException.ServiceUnavailable.class);
        when(booking.lire(RESERVATION, "Bearer token")).thenThrow(panne);
        var erreur = assertThrows(ResponseStatusException.class,
                () -> verification.verifier(RESERVATION, token().build()));
        assertEquals(503, erreur.getStatusCode().value());

        clearInvocations(booking);
        assertDoesNotThrow(() -> verification.verifier(null, token().build()));
        verifyNoInteractions(booking);
    }

    private Jwt.Builder token() {
        return Jwt.withTokenValue("token").header("alg", "RS256").subject("client-keycloak");
    }
}
