package tn.esprit.mrgarita.reclamation.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tn.esprit.mrgarita.reclamation.entity.Reclamation;
import tn.esprit.mrgarita.reclamation.entity.StatutReclamation;
import tn.esprit.mrgarita.reclamation.exception.RegleReclamationException;

final class AccesReclamation {
    private AccesReclamation() {
    }

    static boolean estEquipe(JwtAuthenticationToken utilisateur) {
        return identifie(utilisateur) && (aRole(utilisateur, "ROLE_AGENT") || aRole(utilisateur, "ROLE_ADMIN"));
    }

    static void exigerClient(JwtAuthenticationToken utilisateur) {
        if (!identifie(utilisateur) || !aRole(utilisateur, "ROLE_CLIENT")) {
            throw interdit();
        }
    }

    static void exigerEquipe(JwtAuthenticationToken utilisateur) {
        if (!estEquipe(utilisateur)) {
            throw interdit();
        }
    }

    static void exigerLecture(Reclamation reclamation, JwtAuthenticationToken utilisateur) {
        if (!estEquipe(utilisateur)) {
            exigerProprietaire(reclamation, utilisateur);
        }
    }

    static void exigerModification(Reclamation reclamation, JwtAuthenticationToken utilisateur) {
        exigerProprietaire(reclamation, utilisateur);
        if (reclamation.getStatut() != StatutReclamation.EN_ATTENTE) {
            throw new RegleReclamationException("Cette réclamation est déjà en traitement.");
        }
    }

    private static void exigerProprietaire(Reclamation reclamation, JwtAuthenticationToken utilisateur) {
        exigerClient(utilisateur);
        if (!reclamation.getClientId().equals(utilisateur.getToken().getSubject())) {
            throw interdit();
        }
    }

    private static boolean aRole(JwtAuthenticationToken utilisateur, String role) {
        return utilisateur.getAuthorities().stream().anyMatch(authority -> role.equals(authority.getAuthority()));
    }

    private static boolean identifie(JwtAuthenticationToken utilisateur) {
        String subject = utilisateur.getToken().getSubject();
        return subject != null && !subject.isBlank();
    }

    private static AccessDeniedException interdit() {
        return new AccessDeniedException("Accès à la réclamation refusé.");
    }
}
