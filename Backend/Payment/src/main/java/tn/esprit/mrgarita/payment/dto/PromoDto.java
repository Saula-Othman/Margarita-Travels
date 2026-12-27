package tn.esprit.mrgarita.payment.dto;

/** Answer of Loyalty for a code that can be used (POST /promos/validate). */
public record PromoDto(String code, boolean valid, Integer discountPct) {

    /** Body of the request. */
    public record Check(String code) {}
}
