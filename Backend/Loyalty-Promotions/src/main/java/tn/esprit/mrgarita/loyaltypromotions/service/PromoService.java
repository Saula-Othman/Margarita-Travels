package tn.esprit.mrgarita.loyaltypromotions.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.mrgarita.loyaltypromotions.dto.PromoCodeRequest;
import tn.esprit.mrgarita.loyaltypromotions.dto.PromoCodeResponse;
import tn.esprit.mrgarita.loyaltypromotions.dto.PromoValidateResponse;
import tn.esprit.mrgarita.loyaltypromotions.entity.PromoCode;
import tn.esprit.mrgarita.loyaltypromotions.exception.ConflictException;
import tn.esprit.mrgarita.loyaltypromotions.exception.GoneException;
import tn.esprit.mrgarita.loyaltypromotions.exception.NotFoundException;
import tn.esprit.mrgarita.loyaltypromotions.repository.PromoCodeRepository;

@Service
@RequiredArgsConstructor
public class PromoService {

    private final PromoCodeRepository promoCodeRepository;
    private final Clock clock;

    /** Creates an active promo code. 409 if the code already exists. */
    @Transactional
    public PromoCodeResponse create(PromoCodeRequest request) {
        String code = normalize(request.code());
        if (promoCodeRepository.existsById(code)) {
            throw new ConflictException("Promo code " + code + " already exists");
        }
        PromoCode promo = PromoCode.builder()
                .code(code)
                .discountPct(request.discountPct())
                .expiresAt(request.expiresAt())
                .active(true)
                .build();
        return PromoCodeResponse.from(promoCodeRepository.save(promo));
    }

    /** 404 if unknown or inactive, 410 if expired, otherwise the discount. */
    @Transactional(readOnly = true)
    public PromoValidateResponse validate(String rawCode) {
        String code = normalize(rawCode);
        PromoCode promo = promoCodeRepository.findById(code)
                .filter(PromoCode::isActive)
                .orElseThrow(() -> new NotFoundException("Promo code " + code + " not found"));
        if (promo.isExpired(Instant.now(clock))) {
            throw new GoneException("Promo code " + code + " expired on " + promo.getExpiresAt());
        }
        return new PromoValidateResponse(promo.getCode(), true, promo.getDiscountPct(), promo.getExpiresAt());
    }

    private static String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }
}
