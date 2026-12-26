package tn.esprit.mrgarita.reclamation.client;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingVerificationTest {
    private final BookingClient booking = mock(BookingClient.class);
    private final BookingVerification verification = new BookingVerification(booking);

    @Test
    void verifieLeProprietaireAvecLeJwtCourant() {
        when(booking.lire(17L, "Bearer token")).thenReturn(new BookingClient.BookingDetails(17L, 4L));
        assertDoesNotThrow(() -> verification.verifier(17L, token().claim("user_id", 4).build()));
        verify(booking).lire(17L, "Bearer token");
    }

    @Test
    void refuseUneReservationDUnAutreClient() {
        when(booking.lire(17L, "Bearer token")).thenReturn(new BookingClient.BookingDetails(17L, 7L));
        assertThrows(AccessDeniedException.class, () -> verification.verifier(17L, token().claim("user_id", 4).build()));
    }

    @Test
    void neFaitPasDeCorrespondanceArbitraireEntreLesIdentifiants() {
        var erreur = assertThrows(ResponseStatusException.class, () -> verification.verifier(17L, token().build()));
        assertEquals(503, erreur.getStatusCode().value());
        verifyNoInteractions(booking);
        assertDoesNotThrow(() -> verification.verifier(null, token().build()));
    }

    private Jwt.Builder token() {
        return Jwt.withTokenValue("token").header("alg", "RS256").subject("client-keycloak");
    }
}
