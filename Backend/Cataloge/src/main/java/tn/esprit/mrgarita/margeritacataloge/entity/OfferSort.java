package tn.esprit.mrgarita.margeritacataloge.entity;

import org.springframework.data.domain.Sort;

/** Order of the offers in the list. */
public enum OfferSort {

    /** Best average first, then the most reviewed. */
    RATING(Sort.by(Sort.Order.desc("averageRating").nullsLast(), Sort.Order.desc("reviewCount"))),
    /** Most finished trips first. */
    POPULAR(Sort.by(Sort.Order.desc("bookingCount")));

    private final Sort sort;

    OfferSort(Sort sort) {
        this.sort = sort;
    }

    public static Sort of(OfferSort order) {
        Sort byId = Sort.by("id");
        return order == null ? byId : order.sort.and(byId);
    }
}
