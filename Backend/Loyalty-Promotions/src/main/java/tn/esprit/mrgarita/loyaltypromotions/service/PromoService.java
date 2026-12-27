package tn.esprit.mrgarita.loyaltypromotions.service;

import java.util.List;
import tn.esprit.mrgarita.loyaltypromotions.dto.PromoCodeRequest;
import tn.esprit.mrgarita.loyaltypromotions.dto.PromoCodeResponse;
import tn.esprit.mrgarita.loyaltypromotions.dto.PromoValidateResponse;

public interface PromoService {

    /** Creates an active promo code. 409 if the code already exists. */
    PromoCodeResponse create(PromoCodeRequest request);

    /** All promo codes, newest first (admin page). */
    List<PromoCodeResponse> list();

    /** 404 if unknown, 410 if deactivated or expired, otherwise the discount. */
    PromoValidateResponse validate(String code);
}
