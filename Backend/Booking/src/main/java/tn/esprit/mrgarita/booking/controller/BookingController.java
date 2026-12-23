package tn.esprit.mrgarita.booking.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.mrgarita.booking.dto.BookingRequest;
import tn.esprit.mrgarita.booking.dto.BookingResponse;
import tn.esprit.mrgarita.booking.dto.BookingStatusUpdateRequest;
import tn.esprit.mrgarita.booking.dto.CancellationResponse;
import tn.esprit.mrgarita.booking.service.BookingService;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody BookingRequest request) {
        BookingResponse response = bookingService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable String id) {
        return bookingService.get(id);
    }

    @GetMapping
    public List<BookingResponse> list(@RequestParam(required = false) String clientId) {
        return clientId != null ? bookingService.listByClient(clientId) : bookingService.list();
    }

    @PatchMapping("/{id}/status")
    public BookingResponse updateStatus(@PathVariable String id, @Valid @RequestBody BookingStatusUpdateRequest request) {
        return bookingService.updateStatus(id, request.status());
    }

    @PatchMapping("/{id}/cancel")
    public CancellationResponse cancel(@PathVariable String id) {
        return bookingService.cancel(id);
    }
}
