package tn.esprit.mrgarita.margeritacataloge;

import tn.esprit.mrgarita.margeritacataloge.config.ConflictException;
import tn.esprit.mrgarita.margeritacataloge.config.ResourceNotFoundException;
import tn.esprit.mrgarita.margeritacataloge.dto.DestinationRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.DestinationResponse;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferRequest;
import tn.esprit.mrgarita.margeritacataloge.dto.OfferResponse;
import tn.esprit.mrgarita.margeritacataloge.entity.OfferType;
import tn.esprit.mrgarita.margeritacataloge.service.DestinationService;
import tn.esprit.mrgarita.margeritacataloge.service.OfferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class CatalogeServiceTests {

    @Autowired
    DestinationService destinationService;

    @Autowired
    OfferService offerService;

    @Test
    void createSearchUpdateAndDeleteOffer() {
        DestinationResponse paris = destinationService.create(new DestinationRequest("France", "Paris", "agent-1"));
        OfferResponse offer = offerService.create(new OfferRequest(
                "Paris weekend", OfferType.HOTEL, new BigDecimal("350.00"), 10, paris.id(), "agent-1"));
        assertNotNull(offer.id());
        assertEquals("agent-1", offer.userId());

        assertFalse(offerService.search("paris", OfferType.HOTEL, paris.id(), null, null, true).isEmpty());
        assertTrue(offerService.search(null, OfferType.FLIGHT, null, null, null, null).isEmpty());

        OfferResponse updated = offerService.update(offer.id(), new OfferRequest(
                "Paris weekend", OfferType.HOTEL, new BigDecimal("300.00"), 0, paris.id(), "agent-1"));
        assertEquals(0, updated.availableSeats());
        assertTrue(offerService.search(null, null, null, null, null, true).stream()
                .noneMatch(o -> o.id().equals(offer.id())));

        assertThrows(ConflictException.class, () -> destinationService.delete(paris.id()));
        offerService.delete(offer.id());
        assertThrows(ResourceNotFoundException.class, () -> offerService.findById(offer.id()));
        destinationService.delete(paris.id());
    }

    @Test
    void duplicateDestinationIsRejected() {
        destinationService.create(new DestinationRequest("Italy", "Rome", "agent-1"));
        assertThrows(ConflictException.class,
                () -> destinationService.create(new DestinationRequest("italy", "rome", "agent-1")));
    }
}
