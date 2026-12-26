package tn.esprit.mrgarita.reclamation.controller;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import tn.esprit.mrgarita.reclamation.dto.*;
import tn.esprit.mrgarita.reclamation.entity.Categorie;
import tn.esprit.mrgarita.reclamation.entity.StatutReclamation;
import tn.esprit.mrgarita.reclamation.service.IReclamationService;
import tn.esprit.mrgarita.reclamation.service.IReponseService;

@RestController
@RequestMapping("/tickets")
@Tag(name = "Tickets", description = "Contrat d’équipe")
@ApiResponse(responseCode = "401", description = "Jeton Bearer manquant ou invalide")
@ApiResponse(responseCode = "403", description = "Rôle ou propriétaire non autorisé")
@ApiResponse(responseCode = "404", description = "Ticket ou réservation introuvable")
public class TicketController {
    private final IReclamationService tickets;
    private final IReponseService messages;

    public TicketController(IReclamationService tickets, IReponseService messages) {
        this.tickets = tickets;
        this.messages = messages;
    }

    @PostMapping
    @Operation(summary = "Ouvrir un ticket")
    @ApiResponse(responseCode = "201", description = "Ticket créé")
    @ApiResponse(responseCode = "400", description = "Données invalides")
    public ResponseEntity<Ticket> ouvrir(@Valid @RequestBody OuvrirTicket request, JwtAuthenticationToken utilisateur) {
        String description = request.description() == null || request.description().isBlank()
                ? request.subject() : request.description();
        var modele = new ReclamationRequest(request.subject(), description,
                request.category() == null ? Categorie.AUTRE : request.category(), request.bookingId());
        var ticket = versTicket(tickets.ajouter(modele, utilisateur), List.of());
        URI location = URI.create("tickets/" + ticket.id());
        return ResponseEntity.created(location).body(ticket);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un ticket et ses messages")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<Ticket> lire(@PathVariable long id, JwtAuthenticationToken utilisateur) {
        var ticket = tickets.lire(id, utilisateur);
        return ResponseEntity.ok(versTicket(ticket, lireMessages(id, utilisateur)));
    }

    @PostMapping("/{id}/messages")
    @Operation(summary = "Ajouter un message à un ticket")
    @ApiResponse(responseCode = "201", description = "Message ajouté")
    @ApiResponse(responseCode = "409", description = "Ticket clôturé")
    public ResponseEntity<Message> ajouter(@PathVariable long id, @Valid @RequestBody AjouterMessage request,
                                          JwtAuthenticationToken utilisateur) {
        var reponse = messages.ajouter(id, new ReponseRequest(request.content()), utilisateur);
        return ResponseEntity.status(HttpStatus.CREATED).body(versMessage(reponse));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Clôturer un ticket ou mettre à jour son statut")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<Ticket> statut(@PathVariable long id, @Valid @RequestBody MettreAJourStatus request,
                                         JwtAuthenticationToken utilisateur) {
        var ticket = request.status() == Status.CLOSED
                ? tickets.cloturerTicket(id, utilisateur)
                : tickets.changerStatut(id, request.status().interne, utilisateur);
        return ResponseEntity.ok(versTicket(ticket, lireMessages(id, utilisateur)));
    }

    private List<Message> lireMessages(long id, JwtAuthenticationToken utilisateur) {
        return messages.lire(id, utilisateur).stream().map(TicketController::versMessage).toList();
    }

    private static Message versMessage(ReponseResponse reponse) {
        return new Message(reponse.id(), reponse.agentId(), reponse.message());
    }

    private Ticket versTicket(ReclamationResponse response, List<Message> historique) {
        return new Ticket(response.id(), response.clientId(), response.bookingId(), response.sujet(),
                Status.depuis(response.statut()), historique);
    }

    @JsonIgnoreProperties({"id", "userId", "status", "messages"})
    public record OuvrirTicket(@NotBlank @Size(max = 150) String subject, @Positive Long bookingId,
                               @Size(max = 5000) String description, Categorie category) {
    }

    @JsonIgnoreProperties({"id", "sender"})
    public record AjouterMessage(@NotBlank @Size(max = 5000) String content) {
    }

    public record MettreAJourStatus(@NotNull Status status) {
    }

    public record Ticket(long id, String userId, Long bookingId, String subject, Status status, List<Message> messages) {
    }

    public record Message(long id, String sender, String content) {
    }

    public enum Status {
        OPEN(StatutReclamation.EN_ATTENTE),
        IN_PROGRESS(StatutReclamation.EN_COURS),
        CLOSED(StatutReclamation.RESOLUE),
        REJECTED(StatutReclamation.REJETEE);

        private final StatutReclamation interne;

        Status(StatutReclamation interne) {
            this.interne = interne;
        }

        static Status depuis(StatutReclamation interne) {
            return switch (interne) {
                case EN_ATTENTE -> OPEN;
                case EN_COURS -> IN_PROGRESS;
                case RESOLUE -> CLOSED;
                case REJETEE -> REJECTED;
            };
        }
    }
}
