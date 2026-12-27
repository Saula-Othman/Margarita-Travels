package tn.esprit.mrgarita.margeritacataloge.service;

import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
import tn.esprit.mrgarita.margeritacataloge.config.BadRequestException;
import tn.esprit.mrgarita.margeritacataloge.config.ConflictException;
import tn.esprit.mrgarita.margeritacataloge.config.ResourceNotFoundException;
import tn.esprit.mrgarita.margeritacataloge.dto.AvailabilityResponse;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferResponse;
import tn.esprit.mrgarita.margeritacataloge.entity.Destination;
import tn.esprit.mrgarita.margeritacataloge.entity.Offer;
import tn.esprit.mrgarita.margeritacataloge.entity.OfferSort;
import tn.esprit.mrgarita.margeritacataloge.entity.OfferType;
import tn.esprit.mrgarita.margeritacataloge.messaging.OfferEventPublisher;
import tn.esprit.mrgarita.margeritacataloge.repository.DestinationRepository;
import tn.esprit.mrgarita.margeritacataloge.repository.OfferRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OfferServiceImpl implements OfferService {

    private final OfferRepository offerRepository;
    private final DestinationRepository destinationRepository;
    private final OfferEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public List<OfferResponse> search(String q, OfferType type, Long destinationId,
                                      BigDecimal minPrice, BigDecimal maxPrice, Boolean available, OfferSort sort) {
        Specification<Offer> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("title")), "%" + q.toLowerCase() + "%"));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (destinationId != null) {
                predicates.add(cb.equal(root.get("destination").get("id"), destinationId));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("price"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("price"), maxPrice));
            }
            if (Boolean.TRUE.equals(available)) {
                predicates.add(cb.greaterThan(root.<Integer>get("availableSeats"), 0));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return offerRepository.findAll(spec, OfferSort.of(sort)).stream().map(OfferServiceImpl::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OfferResponse findById(Long id) {
        return toResponse(getEntity(id));
    }

    @Override
    @Transactional
    public OfferResponse create(OfferRequest request, CurrentUser user) {
        Destination destination = findDestination(request.destinationId());
        Offer offer = Offer.builder()
                .title(request.title())
                .type(request.type())
                .price(request.price())
                .availableSeats(request.availableSeats())
                .userId(user.userId())
                .destination(destination)
                .build();
        OfferResponse response = toResponse(offerRepository.save(offer));
        eventPublisher.publish(OfferEventPublisher.CREATED, response);
        return response;
    }

    @Override
    @Transactional
    public OfferResponse update(Long id, OfferRequest request, CurrentUser user) {
        Offer offer = getEntity(id);
        user.checkOwner(offer.getUserId());
        offer.setTitle(request.title());
        offer.setType(request.type());
        offer.setPrice(request.price());
        offer.setAvailableSeats(request.availableSeats());
        offer.setDestination(findDestination(request.destinationId()));
        OfferResponse response = toResponse(offer);
        eventPublisher.publish(OfferEventPublisher.UPDATED, response);
        return response;
    }

    @Override
    @Transactional
    public void delete(Long id, CurrentUser user) {
        Offer offer = getEntity(id);
        user.checkOwner(offer.getUserId());
        OfferResponse response = toResponse(offer);
        offerRepository.delete(offer);
        eventPublisher.publish(OfferEventPublisher.DELETED, response);
    }

    private Offer getEntity(Long id) {
        return offerRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Offer", id));
    }

    private static OfferResponse toResponse(Offer o) {
        return new OfferResponse(o.getId(), o.getTitle(), o.getType(), o.getPrice(), o.getAvailableSeats(),
                o.getUserId(), o.getCreatedAt(), DestinationServiceImpl.toResponse(o.getDestination()),
                o.getAverageRating(), o.getReviewCount(), o.getBookingCount());
    }

    @Override
    @Transactional(readOnly = true)
    public AvailabilityResponse checkAvailability(Long id, int seats) {
        Offer entity = getEntity(id);
        return new AvailabilityResponse(entity.getId(), entity.getAvailableSeats() >= seats,
                entity.getAvailableSeats(), entity.getPrice());
    }

    @Override
    @Transactional
    public OfferResponse reserveSeats(Long id, int seats) {
        checkSeats(seats);
        getEntity(id);
        if (offerRepository.reserveSeats(id, seats) == 0) {
            throw new ConflictException("Offer " + id + " does not have " + seats + " seat(s) left");
        }
        OfferResponse response = toResponse(getEntity(id));
        eventPublisher.publish(OfferEventPublisher.SEATS_CHANGED, response);
        return response;
    }

    @Override
    @Transactional
    public OfferResponse releaseSeats(Long id, int seats) {
        checkSeats(seats);
        getEntity(id);
        offerRepository.releaseSeats(id, seats);
        OfferResponse response = toResponse(getEntity(id));
        eventPublisher.publish(OfferEventPublisher.SEATS_CHANGED, response);
        return response;
    }

    private static void checkSeats(int seats) {
        if (seats < 1) {
            throw new BadRequestException("seats must be at least 1");
        }
    }

    private Destination findDestination(Long id) {
        return destinationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Destination", id));
    }
}
