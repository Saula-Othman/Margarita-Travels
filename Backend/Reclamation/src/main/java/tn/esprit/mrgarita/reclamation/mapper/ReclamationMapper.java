package tn.esprit.mrgarita.reclamation.mapper;

import java.time.Instant;
import tn.esprit.mrgarita.reclamation.dto.*;
import tn.esprit.mrgarita.reclamation.entity.Reclamation;
import tn.esprit.mrgarita.reclamation.entity.Reponse;

public final class ReclamationMapper {
    private ReclamationMapper() {
    }

    public static Reclamation creer(ReclamationRequest request, String clientId, Instant maintenant) {
        return new Reclamation(clientId, request.sujet().strip(), request.description().strip(),
                request.categorie(), request.bookingId(), maintenant);
    }

    public static ReclamationResponse versDto(Reclamation reclamation) {
        return new ReclamationResponse(reclamation.getId(), reclamation.getSujet(),
                reclamation.getDescription(), reclamation.getDateCreation(), reclamation.getDateModification(),
                reclamation.getDateResolution(), reclamation.getStatut(), reclamation.getPriorite(),
                reclamation.getCategorie(), reclamation.getClientId(), reclamation.getBookingId());
    }

    public static ReponseResponse versDto(Reponse reponse) {
        return new ReponseResponse(reponse.getId(), reponse.getMessage(), reponse.getDateReponse(),
                reponse.getAuteurId());
    }
}
