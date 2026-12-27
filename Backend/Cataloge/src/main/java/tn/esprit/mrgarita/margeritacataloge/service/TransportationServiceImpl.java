package tn.esprit.mrgarita.margeritacataloge.service;

import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
import tn.esprit.mrgarita.margeritacataloge.config.BadRequestException;
import tn.esprit.mrgarita.margeritacataloge.config.ConflictException;
import tn.esprit.mrgarita.margeritacataloge.config.ResourceNotFoundException;
import tn.esprit.mrgarita.margeritacataloge.dto.AvailabilityResponse;
import tn.esprit.mrgarita.margeritacataloge.dto.TransportationRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.TransportationResponse;
import tn.esprit.mrgarita.margeritacataloge.entity.Destination;
import tn.esprit.mrgarita.margeritacataloge.entity.TransportMode;
import tn.esprit.mrgarita.margeritacataloge.entity.Transportation;
import tn.esprit.mrgarita.margeritacataloge.repository.DestinationRepository;
import tn.esprit.mrgarita.margeritacataloge.repository.TransportationRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransportationServiceImpl implements TransportationService {

    private final TransportationRepository transportationRepository;
    private final DestinationRepository destinationRepository;

    @Override
    @Transactional(readOnly = true)
    public List<TransportationResponse> search(TransportMode mode, Long departureId, Long arrivalId,
                                               Instant departureAfter, BigDecimal minPrice,
                                               BigDecimal maxPrice, Boolean available) {
        Specification<Transportation> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (mode != null) {
                predicates.add(cb.equal(root.get("mode"), mode));
            }
            if (departureId != null) {
                predicates.add(cb.equal(root.get("departureDestination").get("id"), departureId));
            }
            if (arrivalId != null) {
                predicates.add(cb.equal(root.get("arrivalDestination").get("id"), arrivalId));
            }
            if (departureAfter != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<Instant>get("departureTime"), departureAfter));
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
        return transportationRepository.findAll(spec, Sort.by("departureTime")).stream()
                .map(TransportationServiceImpl::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TransportationResponse findById(Long id) {
        return toResponse(getEntity(id));
    }

    @Override
    @Transactional
    public TransportationResponse create(TransportationRequest request, CurrentUser user) {
        checkRoute(request);
        Transportation transportation = Transportation.builder()
                .mode(request.mode())
                .company(request.company())
                .departureDestination(findDestination(request.departureDestinationId()))
                .arrivalDestination(findDestination(request.arrivalDestinationId()))
                .departureTime(request.departureTime())
                .arrivalTime(request.arrivalTime())
                .price(request.price())
                .availableSeats(request.availableSeats())
                .userId(user.userId())
                .build();
        return toResponse(transportationRepository.save(transportation));
    }

    @Override
    @Transactional
    public TransportationResponse update(Long id, TransportationRequest request, CurrentUser user) {
        checkRoute(request);
        Transportation t = getEntity(id);
        user.checkOwner(t.getUserId());
        Destination departure = findDestination(request.departureDestinationId());
        Destination arrival = findDestination(request.arrivalDestinationId());
        t.setMode(request.mode());
        t.setCompany(request.company());
        t.setDepartureDestination(departure);
        t.setArrivalDestination(arrival);
        t.setDepartureTime(request.departureTime());
        t.setArrivalTime(request.arrivalTime());
        t.setPrice(request.price());
        t.setAvailableSeats(request.availableSeats());
        return toResponse(t);
    }

    @Override
    @Transactional
    public void delete(Long id, CurrentUser user) {
        Transportation transportation = getEntity(id);
        user.checkOwner(transportation.getUserId());
        transportationRepository.delete(transportation);
    }

    private void checkRoute(TransportationRequest request) {
        if (request.departureDestinationId().equals(request.arrivalDestinationId())) {
            throw new BadRequestException("Departure and arrival destinations must be different");
        }
        if (!request.arrivalTime().isAfter(request.departureTime())) {
            throw new BadRequestException("Arrival time must be after departure time");
        }
    }

    private Transportation getEntity(Long id) {
        return transportationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transportation", id));
    }

    private static TransportationResponse toResponse(Transportation t) {
        return new TransportationResponse(t.getId(), t.getMode(), t.getCompany(),
                DestinationServiceImpl.toResponse(t.getDepartureDestination()),
                DestinationServiceImpl.toResponse(t.getArrivalDestination()),
                t.getDepartureTime(), t.getArrivalTime(), t.getPrice(), t.getAvailableSeats(),
                t.getUserId(), t.getCreatedAt());
    }

    @Override
    @Transactional(readOnly = true)
    public AvailabilityResponse checkAvailability(Long id, int seats) {
        Transportation entity = getEntity(id);
        return new AvailabilityResponse(entity.getId(), entity.getAvailableSeats() >= seats,
                entity.getAvailableSeats(), entity.getPrice());
    }

    @Override
    @Transactional
    public TransportationResponse reserveSeats(Long id, int seats) {
        checkSeats(seats);
        getEntity(id);
        if (transportationRepository.reserveSeats(id, seats) == 0) {
            throw new ConflictException("Transportation " + id + " does not have " + seats + " seat(s) left");
        }
        return toResponse(getEntity(id));
    }

    @Override
    @Transactional
    public TransportationResponse releaseSeats(Long id, int seats) {
        checkSeats(seats);
        getEntity(id);
        transportationRepository.releaseSeats(id, seats);
        return toResponse(getEntity(id));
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
