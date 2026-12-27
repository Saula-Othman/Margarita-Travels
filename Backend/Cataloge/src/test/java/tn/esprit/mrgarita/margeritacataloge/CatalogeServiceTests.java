package tn.esprit.mrgarita.margeritacataloge;

import tn.esprit.mrgarita.margeritacataloge.config.ConflictException;
import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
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

    private static final CurrentUser AGENT = new CurrentUser("agent-1", false);

    @Autowired
    DestinationService destinationService;

    @Autowired
    OfferService offerService;

    @Test
    void createSearchUpdateAndDeleteOffer() {
        DestinationResponse paris = destinationService.create(new DestinationRequest("France", "Paris"), AGENT);
        OfferResponse offer = offerService.create(new OfferRequest(
                "Paris weekend", OfferType.HOTEL, new BigDecimal("350.00"), 10, paris.id()), AGENT);
        assertNotNull(offer.id());
        assertEquals("agent-1", offer.userId());

        assertFalse(offerService.search("paris", OfferType.HOTEL, paris.id(), null, null, true, null).isEmpty());
        assertTrue(offerService.search(null, OfferType.FLIGHT, null, null, null, null, null).isEmpty());

        OfferResponse updated = offerService.update(offer.id(), new OfferRequest(
                "Paris weekend", OfferType.HOTEL, new BigDecimal("300.00"), 0, paris.id()), AGENT);
        assertEquals(0, updated.availableSeats());
        assertTrue(offerService.search(null, null, null, null, null, true, null).stream()
                .noneMatch(o -> o.id().equals(offer.id())));

        assertThrows(ConflictException.class, () -> destinationService.delete(paris.id(), AGENT));
        offerService.delete(offer.id(), AGENT);
        assertThrows(ResourceNotFoundException.class, () -> offerService.findById(offer.id()));
        destinationService.delete(paris.id(), AGENT);
    }

    @Test
    void duplicateDestinationIsRejected() {
        destinationService.create(new DestinationRequest("Italy", "Rome"), AGENT);
        assertThrows(ConflictException.class,
                () -> destinationService.create(new DestinationRequest("italy", "rome"), AGENT));
    }
}
