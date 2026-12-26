package tn.esprit.mrgarita.reclamation.service;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Objects;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.reclamation.client.BookingVerification;
import tn.esprit.mrgarita.reclamation.dto.*;
import tn.esprit.mrgarita.reclamation.entity.*;
import tn.esprit.mrgarita.reclamation.event.TicketEvent;
import tn.esprit.mrgarita.reclamation.exception.ReclamationIntrouvableException;
import tn.esprit.mrgarita.reclamation.mapper.ReclamationMapper;
import tn.esprit.mrgarita.reclamation.repository.ReclamationRepository;
import tn.esprit.mrgarita.reclamation.repository.ReclamationSpecifications;

@Service
@Transactional(readOnly = true)
public class ReclamationServiceImpl implements IReclamationService {
    private final ReclamationRepository repository;
    private final BookingVerification booking;
    private final ApplicationEventPublisher events;

    public ReclamationServiceImpl(ReclamationRepository repository, BookingVerification booking,
                                  ApplicationEventPublisher events) {
        this.repository = repository;
        this.booking = booking;
        this.events = events;
    }

    @Override
    @Transactional
    public ReclamationResponse ajouter(ReclamationRequest request, JwtAuthenticationToken utilisateur) {
        AccesReclamation.exigerClient(utilisateur);
        booking.verifier(request.bookingId(), utilisateur.getToken());
        var reclamation = repository.save(ReclamationMapper.creer(request, utilisateur.getToken().getSubject(),
                Instant.now()));
        publier("ticket.opened", reclamation);
        return ReclamationMapper.versDto(reclamation);
    }

    @Override
    public ReclamationResponse lire(long id, JwtAuthenticationToken utilisateur) {
        var reclamation = repository.findById(id).orElseThrow(() -> new ReclamationIntrouvableException(id));
        AccesReclamation.exigerLecture(reclamation, utilisateur);
        return ReclamationMapper.versDto(reclamation);
    }

    @Override
    @Transactional
    public ReclamationResponse modifier(long id, ReclamationUpdateRequest request, JwtAuthenticationToken utilisateur) {
        var reclamation = verrouiller(id);
        AccesReclamation.exigerModification(reclamation, utilisateur);
        if (!Objects.equals(request.bookingId(), reclamation.getBookingId())) {
            booking.verifier(request.bookingId(), utilisateur.getToken());
        }
        reclamation.modifier(request.sujet().strip(), request.description().strip(), request.categorie(),
                request.bookingId(), Instant.now());
        return ReclamationMapper.versDto(reclamation);
    }

    @Override
    @Transactional
    public void supprimer(long id, JwtAuthenticationToken utilisateur) {
        var reclamation = verrouiller(id);
        AccesReclamation.exigerModification(reclamation, utilisateur);
        repository.delete(reclamation);
    }

    @Override
    public PageReclamationResponse rechercher(FiltreReclamation filtre, Pageable page, JwtAuthenticationToken utilisateur) {
        if (AccesReclamation.estEquipe(utilisateur)) {
            return chercher(filtre, page, null, false);
        }
        return mesReclamations(filtre, page, utilisateur);
    }

    @Override
    public PageReclamationResponse mesReclamations(FiltreReclamation filtre, Pageable page, JwtAuthenticationToken utilisateur) {
        AccesReclamation.exigerClient(utilisateur);
        return chercher(filtre, page, utilisateur.getToken().getSubject(), false);
    }

    @Override
    public PageReclamationResponse urgentes(Pageable page, JwtAuthenticationToken utilisateur) {
        AccesReclamation.exigerEquipe(utilisateur);
        return chercher(new FiltreReclamation(null, Priorite.HAUTE, null, null, null), page, null, true);
    }

    @Override
    @Transactional
    public ReclamationResponse changerStatut(long id, StatutReclamation statut, JwtAuthenticationToken utilisateur) {
        AccesReclamation.exigerEquipe(utilisateur);
        return appliquerStatut(verrouiller(id), statut, Instant.now());
    }

    @Override
    @Transactional
    public ReclamationResponse cloturerTicket(long id, JwtAuthenticationToken utilisateur) {
        AccesReclamation.exigerEquipe(utilisateur);
        var ticket = verrouiller(id);
        Instant maintenant = Instant.now();
        if (ticket.getStatut() == StatutReclamation.EN_ATTENTE) {
            ticket.changerStatut(StatutReclamation.EN_COURS, maintenant);
        }
        return appliquerStatut(ticket, StatutReclamation.RESOLUE, maintenant);
    }

    @Override
    @Transactional
    public ReclamationResponse changerPriorite(long id, Priorite priorite, JwtAuthenticationToken utilisateur) {
        AccesReclamation.exigerEquipe(utilisateur);
        var reclamation = verrouiller(id);
        reclamation.changerPriorite(priorite, Instant.now());
        return ReclamationMapper.versDto(reclamation);
    }

    @Override
    public StatistiquesReclamationResponse statistiques(JwtAuthenticationToken utilisateur) {
        AccesReclamation.exigerEquipe(utilisateur);
        var chiffres = new EnumMap<StatutReclamation, Long>(StatutReclamation.class);
        for (var statut : StatutReclamation.values()) {
            chiffres.put(statut, 0L);
        }
        repository.compterParStatut().forEach(ligne -> chiffres.put(ligne.getStatut(), ligne.getTotal()));
        long total = chiffres.values().stream().mapToLong(Long::longValue).sum();
        return new StatistiquesReclamationResponse(total, chiffres);
    }

    private PageReclamationResponse chercher(FiltreReclamation filtre, Pageable page, String client, boolean urgentes) {
        return PageReclamationResponse.depuis(repository.findAll(
                ReclamationSpecifications.filtrer(filtre, client, urgentes), page).map(ReclamationMapper::versDto));
    }

    private Reclamation verrouiller(long id) {
        return repository.verrouiller(id).orElseThrow(() -> new ReclamationIntrouvableException(id));
    }

    private ReclamationResponse appliquerStatut(Reclamation reclamation, StatutReclamation statut, Instant maintenant) {
        boolean dejaCloturee = reclamation.getStatut().estCloturee();
        reclamation.changerStatut(statut, maintenant);
        if (!dejaCloturee && statut.estCloturee()) {
            publier("ticket.closed", reclamation);
        }
        return ReclamationMapper.versDto(reclamation);
    }

    private void publier(String type, Reclamation reclamation) {
        events.publishEvent(TicketEvent.creer(type, reclamation.getId(), reclamation.getBookingId()));
    }
}
