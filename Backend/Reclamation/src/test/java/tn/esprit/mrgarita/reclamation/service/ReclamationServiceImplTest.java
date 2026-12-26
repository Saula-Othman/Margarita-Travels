package tn.esprit.mrgarita.reclamation.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import tn.esprit.mrgarita.reclamation.client.BookingVerification;
import tn.esprit.mrgarita.reclamation.dto.ReclamationUpdateRequest;
import tn.esprit.mrgarita.reclamation.entity.*;
import tn.esprit.mrgarita.reclamation.event.TicketEvent;
import tn.esprit.mrgarita.reclamation.exception.RegleReclamationException;
import tn.esprit.mrgarita.reclamation.repository.ReclamationRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class ReclamationServiceImplTest {
    private final ReclamationRepository repository = mock(ReclamationRepository.class);
    private final BookingVerification booking = mock(BookingVerification.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final ReclamationServiceImpl service = new ReclamationServiceImpl(repository, booking, events);

    @Test
    void protegeLaLectureEtLaModificationDesReclamationsDUnAutreClient() {
        var reclamation = reclamation();
        when(repository.findById(6L)).thenReturn(Optional.of(reclamation));
        when(repository.verrouiller(6L)).thenReturn(Optional.of(reclamation));
        var autre = compte("autre", "CLIENT");

        assertThrows(AccessDeniedException.class, () -> service.lire(6, autre));
        assertThrows(AccessDeniedException.class, () -> service.modifier(6,
                new ReclamationUpdateRequest("Sujet modifié", "Description", Categorie.SERVICE, null), autre));
        verifyNoInteractions(booking, events);
    }

    @Test
    void fermeUnTicketUneSeuleFois() {
        when(repository.verrouiller(6L)).thenReturn(Optional.of(reclamation()));
        var agent = compte("agent", "AGENT");

        var ferme = service.cloturerTicket(6, agent);
        assertEquals(StatutReclamation.RESOLUE, ferme.statut());
        assertNotNull(ferme.dateResolution());
        assertEquals(ferme.dateResolution(), service.cloturerTicket(6, agent).dateResolution());
        assertThrows(RegleReclamationException.class,
                () -> service.changerStatut(6, StatutReclamation.EN_COURS, agent));
        verify(events).publishEvent(argThat((TicketEvent event) ->
                event.type().equals("ticket.closed") && event.data().ticketId() == 6));
    }

    private Reclamation reclamation() {
        var reclamation = new Reclamation("proprietaire", "Sujet", "Description", Categorie.SERVICE, null, Instant.now());
        ReflectionTestUtils.setField(reclamation, "id", 6L);
        return reclamation;
    }

    private JwtAuthenticationToken compte(String sujet, String role) {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "RS256").subject(sujet).build();
        return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }
}
