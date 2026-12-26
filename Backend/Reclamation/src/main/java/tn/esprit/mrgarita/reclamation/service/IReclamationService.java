package tn.esprit.mrgarita.reclamation.service;

import org.springframework.data.domain.Pageable;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tn.esprit.mrgarita.reclamation.dto.*;
import tn.esprit.mrgarita.reclamation.entity.Priorite;
import tn.esprit.mrgarita.reclamation.entity.StatutReclamation;

public interface IReclamationService {
    ReclamationResponse ajouter(ReclamationRequest request, JwtAuthenticationToken utilisateur);
    ReclamationResponse lire(long id, JwtAuthenticationToken utilisateur);
    ReclamationResponse modifier(long id, ReclamationUpdateRequest request, JwtAuthenticationToken utilisateur);
    void supprimer(long id, JwtAuthenticationToken utilisateur);
    PageReclamationResponse rechercher(FiltreReclamation filtre, Pageable page, JwtAuthenticationToken utilisateur);
    PageReclamationResponse mesReclamations(FiltreReclamation filtre, Pageable page, JwtAuthenticationToken utilisateur);
    PageReclamationResponse urgentes(Pageable page, JwtAuthenticationToken utilisateur);
    ReclamationResponse changerStatut(long id, StatutReclamation statut, JwtAuthenticationToken utilisateur);
    ReclamationResponse cloturerTicket(long id, JwtAuthenticationToken utilisateur);
    ReclamationResponse changerPriorite(long id, Priorite priorite, JwtAuthenticationToken utilisateur);
    StatistiquesReclamationResponse statistiques(JwtAuthenticationToken utilisateur);
}
