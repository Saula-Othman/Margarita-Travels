package tn.esprit.mrgarita.reclamation.service;

import java.util.List;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tn.esprit.mrgarita.reclamation.dto.ReponseRequest;
import tn.esprit.mrgarita.reclamation.dto.ReponseResponse;

public interface IReponseService {
    ReponseResponse ajouter(long reclamationId, ReponseRequest request, JwtAuthenticationToken utilisateur);
    List<ReponseResponse> lire(long reclamationId, JwtAuthenticationToken utilisateur);
}
