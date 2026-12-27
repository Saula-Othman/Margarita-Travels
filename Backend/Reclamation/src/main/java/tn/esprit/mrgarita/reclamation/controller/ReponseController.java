package tn.esprit.mrgarita.reclamation.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import tn.esprit.mrgarita.reclamation.dto.ReponseRequest;
import tn.esprit.mrgarita.reclamation.dto.ReponseResponse;
import tn.esprit.mrgarita.reclamation.service.IReponseService;

@RestController
@RequestMapping("/api/reclamations/{id}/reponses")
@Tag(name = "Réponses")
@ApiResponse(responseCode = "401", description = "Jeton Bearer manquant ou invalide")
@ApiResponse(responseCode = "403", description = "Rôle ou propriétaire non autorisé")
@ApiResponse(responseCode = "404", description = "Réclamation introuvable")
public class ReponseController {
    private final IReponseService reponses;

    public ReponseController(IReponseService reponses) {
        this.reponses = reponses;
    }

    @PostMapping
    @Operation(summary = "Répondre : le client propriétaire, un agent ou un administrateur")
    @ApiResponse(responseCode = "201", description = "Réponse ajoutée")
    @ApiResponse(responseCode = "400", description = "Message invalide")
    @ApiResponse(responseCode = "409", description = "Réclamation clôturée")
    public ResponseEntity<ReponseResponse> ajouter(@PathVariable long id, @Valid @RequestBody ReponseRequest request,
                                                   JwtAuthenticationToken utilisateur) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reponses.ajouter(id, request, utilisateur));
    }

    @GetMapping
    @Operation(summary = "Consulter l'historique des réponses")
    @ApiResponse(responseCode = "200", description = "Opération réussie")
    public ResponseEntity<List<ReponseResponse>> lire(@PathVariable long id, JwtAuthenticationToken utilisateur) {
        return ResponseEntity.ok(reponses.lire(id, utilisateur));
    }
}
