package tn.esprit.mrgarita.margeritacataloge;

import tn.esprit.mrgarita.margeritacataloge.config.BadRequestException;
import tn.esprit.mrgarita.margeritacataloge.config.ConflictException;
import tn.esprit.mrgarita.margeritacataloge.config.CurrentUser;
import tn.esprit.mrgarita.margeritacataloge.dto.AvailabilityResponse;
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
class SeatsServiceTests {

    private static final CurrentUser AGENT = new CurrentUser("agent-1", false);

    @Autowired
    DestinationService destinationService;

    @Autowired
    OfferService offerService;

    @Test
    void reserveAndReleaseSeats() {
        DestinationResponse d = destinationService.create(new DestinationRequest("Greece", "Athens"), AGENT);
        OfferResponse offer = offerService.create(new OfferRequest(
                "Athens tour", OfferType.TOUR, new BigDecimal("120.00"), 5, d.id()), AGENT);

        AvailabilityResponse ok = offerService.checkAvailability(offer.id(), 5);
        assertTrue(ok.available());
        assertFalse(offerService.checkAvailability(offer.id(), 6).available());

        assertEquals(2, offerService.reserveSeats(offer.id(), 3).availableSeats());
        assertThrows(ConflictException.class, () -> offerService.reserveSeats(offer.id(), 3));
        assertEquals(2, offerService.findById(offer.id()).availableSeats());

        assertEquals(4, offerService.releaseSeats(offer.id(), 2).availableSeats());
        assertThrows(BadRequestException.class, () -> offerService.reserveSeats(offer.id(), 0));
    }
}
