package tn.esprit.mrgarita.reclamation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import tn.esprit.mrgarita.reclamation.dto.*;
import tn.esprit.mrgarita.reclamation.service.IReclamationService;

@RestController
@RequestMapping("/api/reclamations")
@Tag(name = "Réclamations")
@ApiResponse(responseCode = "400", description = "Données ou paramètres invalides")
@ApiResponse(responseCode = "401", description = "Jeton Bearer manquant ou invalide")
@ApiResponse(responseCode = "403", description = "Rôle ou propriétaire non autorisé")
@ApiResponse(responseCode = "404", description = "Réclamation ou réservation introuvable")
@ApiResponse(responseCode = "409", description = "Conflit avec le statut actuel")
@ApiResponse(responseCode = "500", description = "Erreur interne")
public class ReclamationController {
    private final IReclamationService service;

    public ReclamationController(IReclamationService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Créer une réclamation pour le client connecté")
    @ApiResponse(responseCode = "201", description = "Réclamation créée")
    public ResponseEntity<ReclamationResponse> ajouter(@Valid @RequestBody ReclamationRequest request,
                                                      JwtAuthenticationToken utilisateur) {
        var resultat = service.ajouter(request, utilisateur);
        return ResponseEntity.created(URI.create("reclamations/" + resultat.id())).body(resultat);
    }

    @GetMapping({ "", "/filtre" })
    @Operation(summary = "Lister et filtrer les réclamations autorisées")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<PageReclamationResponse> rechercher(
            @Valid @ModelAttribute @ParameterObject FiltreReclamation filtre,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "DESC") Sort.Direction direction,
            JwtAuthenticationToken utilisateur) {
        return ResponseEntity.ok(service.rechercher(filtre, pagination(page, size, direction), utilisateur));
    }

    @GetMapping("/me")
    @Operation(summary = "Lister les réclamations du client connecté")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<PageReclamationResponse> mesReclamations(
            @Valid @ModelAttribute @ParameterObject FiltreReclamation filtre,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "DESC") Sort.Direction direction,
            JwtAuthenticationToken utilisateur) {
        return ResponseEntity.ok(service.mesReclamations(filtre, pagination(page, size, direction), utilisateur));
    }

    @GetMapping("/urgentes")
    @Operation(summary = "Lister les réclamations ouvertes de priorité haute")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<PageReclamationResponse> urgentes(
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "DESC") Sort.Direction direction,
            JwtAuthenticationToken utilisateur) {
        return ResponseEntity.ok(service.urgentes(pagination(page, size, direction), utilisateur));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une réclamation")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<ReclamationResponse> lire(@PathVariable long id, JwtAuthenticationToken utilisateur) {
        return ResponseEntity.ok(service.lire(id, utilisateur));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier sa réclamation en attente")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<ReclamationResponse> modifier(@PathVariable long id,
            @Valid @RequestBody ReclamationUpdateRequest request, JwtAuthenticationToken utilisateur) {
        return ResponseEntity.ok(service.modifier(id, request, utilisateur));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer sa réclamation en attente")
    @ApiResponse(responseCode = "204", description = "Réclamation supprimée", content = @Content)
    public ResponseEntity<Void> supprimer(@PathVariable long id, JwtAuthenticationToken utilisateur) {
        service.supprimer(id, utilisateur);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/statut")
    @Operation(summary = "Changer le statut d'une réclamation")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<ReclamationResponse> statut(@PathVariable long id,
            @Valid @RequestBody StatutUpdateRequest request, JwtAuthenticationToken utilisateur) {
        return ResponseEntity.ok(service.changerStatut(id, request.statut(), utilisateur));
    }

    @PatchMapping("/{id}/priorite")
    @Operation(summary = "Changer la priorité d'une réclamation")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<ReclamationResponse> priorite(@PathVariable long id,
            @Valid @RequestBody PrioriteUpdateRequest request, JwtAuthenticationToken utilisateur) {
        return ResponseEntity.ok(service.changerPriorite(id, request.priorite(), utilisateur));
    }

    @GetMapping("/statistiques")
    @Operation(summary = "Compter les réclamations par statut")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<StatistiquesReclamationResponse> statistiques(JwtAuthenticationToken utilisateur) {
        return ResponseEntity.ok(service.statistiques(utilisateur));
    }

    private PageRequest pagination(int page, int size, Sort.Direction direction) {
        return PageRequest.of(page, size, Sort.by(direction, "dateCreation", "id"));
    }
}
