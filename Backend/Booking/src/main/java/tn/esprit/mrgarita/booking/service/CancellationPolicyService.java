package tn.esprit.mrgarita.booking.service;

import tn.esprit.mrgarita.booking.dto.CancellationPolicyRequest;
import tn.esprit.mrgarita.booking.dto.CancellationPolicyResponse;
import tn.esprit.mrgarita.booking.entity.CancellationPolicy;

import java.util.List;

/** A policy used by a booking cannot be changed or deleted (409): the client accepted it. */
public interface CancellationPolicyService {

    CancellationPolicyResponse create(CancellationPolicyRequest request);

    CancellationPolicyResponse get(String id);

    List<CancellationPolicyResponse> list();

    CancellationPolicyResponse update(String id, CancellationPolicyRequest request);

    void delete(String id);

    /** For BookingService only: a booking keeps a link to its policy. */
    CancellationPolicy findEntity(String id);
}
