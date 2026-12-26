package tn.esprit.mrgarita.loyaltypromotions.dto;

import java.time.Instant;
import tn.esprit.mrgarita.loyaltypromotions.entity.LoyaltyAccount;

public record LoyaltyAccountResponse(String userId, long points, Instant updatedAt) {

    public static LoyaltyAccountResponse from(LoyaltyAccount account) {
        return new LoyaltyAccountResponse(account.getUserId(), account.getPoints(), account.getUpdatedAt());
    }
}
