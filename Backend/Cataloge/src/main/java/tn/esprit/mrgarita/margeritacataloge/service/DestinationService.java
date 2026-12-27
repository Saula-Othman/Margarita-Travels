package tn.esprit.mrgarita.margeritacataloge.service;

import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
import tn.esprit.mrgarita.margeritacataloge.dto.DestinationRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.DestinationResponse;

import java.util.List;

public interface DestinationService {

    List<DestinationResponse> findAll();

    DestinationResponse findById(Long id);

    DestinationResponse create(DestinationRequest request, CurrentUser user);

    DestinationResponse update(Long id, DestinationRequest request, CurrentUser user);

    /** Fails with a conflict if the destination is still used by an offer or a transportation. */
    void delete(Long id, CurrentUser user);
}
