package tn.esprit.mrgarita.booking.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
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
import tn.esprit.mrgarita.booking.service.ResourceNotFoundException;

import java.util.List;

@RestController
@RequestMapping("/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody BookingRequest request, Authentication user) {
        if (!isStaff(user) && !user.getName().equals(request.userId())) {
            throw new AccessDeniedException("A client can only book for himself");
        }
        BookingResponse response = bookingService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable String id, Authentication user) {
        // No token: the call comes from another service (see SecurityConfig)
        return user == null ? bookingService.get(id) : findAllowed(id, user);
    }

    /** Staff see all the bookings, a client sees only his own. */
    @GetMapping
    public List<BookingResponse> list(@RequestParam(required = false) String userId, Authentication user) {
        if (isStaff(user)) {
            return userId != null ? bookingService.listByUser(userId) : bookingService.list();
        }
        if (userId != null && !userId.equals(user.getName())) {
            throw new AccessDeniedException("A client can only see his own bookings");
        }
        return bookingService.listByUser(user.getName());
    }

    @PatchMapping("/{id}/status")
    public BookingResponse updateStatus(@PathVariable String id, @Valid @RequestBody BookingStatusUpdateRequest request) {
        return bookingService.updateStatus(id, request.status());
    }

    @PatchMapping("/{id}/cancel")
    public CancellationResponse cancel(@PathVariable String id, Authentication user) {
        findAllowed(id, user);
        return bookingService.cancel(id);
    }

    /** 404 and not 403, so a client cannot find out which bookings exist. */
    private BookingResponse findAllowed(String id, Authentication user) {
        BookingResponse booking = bookingService.get(id);
        if (!isStaff(user) && !booking.userId().equals(user.getName())) {
            throw new ResourceNotFoundException("Booking not found: " + id);
        }
        return booking;
    }

    private static boolean isStaff(Authentication user) {
        return user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> "ROLE_AGENT".equals(role) || "ROLE_ADMIN".equals(role));
    }
}
