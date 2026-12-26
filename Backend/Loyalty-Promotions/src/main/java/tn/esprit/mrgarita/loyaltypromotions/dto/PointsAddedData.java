package tn.esprit.mrgarita.loyaltypromotions.dto;

/** data of the points.added event, published by this service. */
public record PointsAddedData(String userId, long points) {
}
