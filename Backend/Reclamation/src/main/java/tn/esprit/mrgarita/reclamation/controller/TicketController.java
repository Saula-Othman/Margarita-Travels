package tn.esprit.mrgarita.reclamation.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.util.ArrayList;
import com.fasterxml.jackson.annotation.JsonAlias;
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

    @GetMapping
    @Operation(summary = "Lister les tickets : un client voit les siens, l'équipe voit tout")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<List<Ticket>> lister(@RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
                                               @RequestParam(defaultValue = "100") @Min(1) @Max(100) int size,
                                               JwtAuthenticationToken utilisateur) {
        var recents = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "dateCreation", "id"));
        var resultat = tickets.rechercher(new FiltreReclamation(null, null, null, null, null), recents, utilisateur)
                .content();
        var reponses = messages.lireParReclamation(resultat.stream().map(ReclamationResponse::id).toList());
        return ResponseEntity.ok(resultat.stream()
                .map(ticket -> versTicket(ticket, reponses.getOrDefault(ticket.id(), List.of()))).toList());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un ticket et ses messages")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<Ticket> lire(@PathVariable long id, JwtAuthenticationToken utilisateur) {
        var ticket = tickets.lire(id, utilisateur);
        return ResponseEntity.ok(versTicket(ticket, messages.lire(id, utilisateur)));
    }

    @PostMapping("/{id}/messages")
    @Operation(summary = "Ajouter un message à un ticket")
    @ApiResponse(responseCode = "201", description = "Message ajouté")
    @ApiResponse(responseCode = "409", description = "Ticket clôturé")
    public ResponseEntity<Message> ajouter(@PathVariable long id, @Valid @RequestBody AjouterMessage request,
                                          JwtAuthenticationToken utilisateur) {
        var reponse = messages.ajouter(id, new ReponseRequest(request.content()), utilisateur);
        String client = tickets.lire(id, utilisateur).clientId();
        return ResponseEntity.status(HttpStatus.CREATED).body(versMessage(reponse, client));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Clôturer un ticket ou mettre à jour son statut")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<Ticket> statut(@PathVariable long id, @Valid @RequestBody MettreAJourStatus request,
                                         JwtAuthenticationToken utilisateur) {
        var ticket = request.status() == Status.CLOSED
                ? tickets.cloturerTicket(id, utilisateur)
                : tickets.changerStatut(id, request.status().interne, utilisateur);
        return ResponseEntity.ok(versTicket(ticket, messages.lire(id, utilisateur)));
    }

    private static Message versMessage(ReponseResponse reponse, String clientId) {
        return new Message(reponse.id(), reponse.auteurId().equals(clientId) ? Sender.CLIENT : Sender.AGENCY,
                reponse.message());
    }

    /** Le premier message (id 0) est la description écrite par le client à l'ouverture. */
    private static Ticket versTicket(ReclamationResponse response, List<ReponseResponse> reponses) {
        var historique = new ArrayList<Message>();
        historique.add(new Message(0, Sender.CLIENT, response.description()));
        reponses.forEach(reponse -> historique.add(versMessage(reponse, response.clientId())));
        return new Ticket(response.id(), response.clientId(), response.bookingId(), response.sujet(),
                Status.depuis(response.statut()), historique);
    }

    @JsonIgnoreProperties({"id", "userId", "status", "messages"})
    public record OuvrirTicket(@NotBlank @Size(max = 150) String subject, @Pattern(regexp = "[0-9a-fA-F-]{36}") String bookingId,
                               @JsonAlias("content") @Size(max = 5000) String description, Categorie category) {
    }

    @JsonIgnoreProperties({"id", "sender"})
    public record AjouterMessage(@NotBlank @Size(max = 5000) String content) {
    }

    public record MettreAJourStatus(@NotNull Status status) {
    }

    public record Ticket(long id, String userId, String bookingId, String subject, Status status, List<Message> messages) {
    }

    public record Message(long id, Sender sender, String content) {
    }

    public enum Sender {
        CLIENT,
        AGENCY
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
