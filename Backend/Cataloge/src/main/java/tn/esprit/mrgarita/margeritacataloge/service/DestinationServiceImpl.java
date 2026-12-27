package tn.esprit.mrgarita.margeritacataloge.service;

import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
import tn.esprit.mrgarita.margeritacataloge.config.ConflictException;
import tn.esprit.mrgarita.margeritacataloge.config.ResourceNotFoundException;
import tn.esprit.mrgarita.margeritacataloge.dto.DestinationRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.DestinationResponse;
import tn.esprit.mrgarita.margeritacataloge.entity.Destination;
import tn.esprit.mrgarita.margeritacataloge.repository.DestinationRepository;
import tn.esprit.mrgarita.margeritacataloge.repository.OfferRepository;
import tn.esprit.mrgarita.margeritacataloge.repository.TransportationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DestinationServiceImpl implements DestinationService {

    private final DestinationRepository destinationRepository;
    private final OfferRepository offerRepository;
    private final TransportationRepository transportationRepository;

    @Override
    @Transactional(readOnly = true)
    public List<DestinationResponse> findAll() {
        return destinationRepository.findAll().stream().map(DestinationServiceImpl::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DestinationResponse findById(Long id) {
        return toResponse(getEntity(id));
    }

    @Override
    @Transactional
    public DestinationResponse create(DestinationRequest request, CurrentUser user) {
        if (destinationRepository.existsByCountryIgnoreCaseAndCityIgnoreCase(request.country(), request.city())) {
            throw new ConflictException("Destination " + request.city() + ", " + request.country() + " already exists");
        }
        Destination destination = Destination.builder()
                .country(request.country())
                .city(request.city())
                .userId(user.userId())
                .build();
        return toResponse(destinationRepository.save(destination));
    }

    @Override
    @Transactional
    public DestinationResponse update(Long id, DestinationRequest request, CurrentUser user) {
        Destination destination = getEntity(id);
        user.checkOwner(destination.getUserId());
        if (destinationRepository.existsByCountryIgnoreCaseAndCityIgnoreCaseAndIdNot(
                request.country(), request.city(), id)) {
            throw new ConflictException("Destination " + request.city() + ", " + request.country() + " already exists");
        }
        destination.setCountry(request.country());
        destination.setCity(request.city());
        return toResponse(destination);
    }

    @Override
    @Transactional
    public void delete(Long id, CurrentUser user) {
        Destination destination = getEntity(id);
        user.checkOwner(destination.getUserId());
        if (offerRepository.existsByDestinationId(id)
                || transportationRepository.existsByDepartureDestinationIdOrArrivalDestinationId(id, id)) {
            throw new ConflictException("Destination " + id + " is still used by offers or transportations");
        }
        destinationRepository.delete(destination);
    }

    Destination getEntity(Long id) {
        return destinationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Destination", id));
    }

    static DestinationResponse toResponse(Destination d) {
        return new DestinationResponse(d.getId(), d.getCountry(), d.getCity(), d.getUserId());
    }
}
