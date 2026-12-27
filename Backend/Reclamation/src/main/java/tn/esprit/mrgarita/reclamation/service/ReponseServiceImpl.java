package tn.esprit.mrgarita.reclamation.service;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import java.time.Instant;
import java.util.List;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.reclamation.dto.ReponseRequest;
import tn.esprit.mrgarita.reclamation.dto.ReponseResponse;
import tn.esprit.mrgarita.reclamation.exception.ReclamationIntrouvableException;
import tn.esprit.mrgarita.reclamation.mapper.ReclamationMapper;
import tn.esprit.mrgarita.reclamation.repository.ReclamationRepository;
import tn.esprit.mrgarita.reclamation.repository.ReponseRepository;

@Service
@Transactional(readOnly = true)
public class ReponseServiceImpl implements IReponseService {
    private final ReclamationRepository reclamations;
    private final ReponseRepository reponses;

    public ReponseServiceImpl(ReclamationRepository reclamations, ReponseRepository reponses) {
        this.reclamations = reclamations;
        this.reponses = reponses;
    }

    @Override
    @Transactional
    public ReponseResponse ajouter(long reclamationId, ReponseRequest request, JwtAuthenticationToken utilisateur) {
        var reclamation = reclamations.verrouiller(reclamationId)
                .orElseThrow(() -> new ReclamationIntrouvableException(reclamationId));
        AccesReclamation.exigerLecture(reclamation, utilisateur);
        var reponse = reclamation.ajouterReponse(utilisateur.getToken().getSubject(),
                request.message().strip(), Instant.now());
        return ReclamationMapper.versDto(reponses.save(reponse));
    }

    @Override
    public List<ReponseResponse> lire(long reclamationId, JwtAuthenticationToken utilisateur) {
        var reclamation = reclamations.findById(reclamationId)
                .orElseThrow(() -> new ReclamationIntrouvableException(reclamationId));
        AccesReclamation.exigerLecture(reclamation, utilisateur);
        return reponses.findByReclamationIdOrderByDateReponseAscIdAsc(reclamationId).stream()
                .map(ReclamationMapper::versDto).toList();
    }

    @Override
    public Map<Long, List<ReponseResponse>> lireParReclamation(Collection<Long> reclamationIds) {
        return reponses.findByReclamationIdInOrderByDateReponseAscIdAsc(reclamationIds).stream()
                .collect(Collectors.groupingBy(reponse -> reponse.getReclamation().getId(),
                        Collectors.mapping(ReclamationMapper::versDto, Collectors.toList())));
    }
}
