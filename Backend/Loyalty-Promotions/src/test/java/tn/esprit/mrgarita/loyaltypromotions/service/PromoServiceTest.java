package tn.esprit.mrgarita.loyaltypromotions.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import tn.esprit.mrgarita.loyaltypromotions.dto.PromoCodeRequest;
import tn.esprit.mrgarita.loyaltypromotions.dto.PromoCodeResponse;
import tn.esprit.mrgarita.loyaltypromotions.entity.PromoCode;
import tn.esprit.mrgarita.loyaltypromotions.exception.ConflictException;
import tn.esprit.mrgarita.loyaltypromotions.exception.GoneException;
import tn.esprit.mrgarita.loyaltypromotions.exception.NotFoundException;
import tn.esprit.mrgarita.loyaltypromotions.repository.PromoCodeRepository;

@ExtendWith(MockitoExtension.class)
class PromoServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Mock
    private PromoCodeRepository repository;

    private PromoService service;

    @BeforeEach
    void setUp() {
        service = new PromoServiceImpl(repository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static PromoCode promo(String code, Instant expiresAt, boolean active) {
        return PromoCode.builder().code(code).discountPct(15).expiresAt(expiresAt).active(active).build();
    }

    @Test
    void createStoresCodeInUpperCase() {
        when(repository.existsById("SUMMER26")).thenReturn(false);
        when(repository.save(any(PromoCode.class))).thenAnswer(inv -> inv.getArgument(0));

        PromoCodeResponse response = service.create(
                new PromoCodeRequest(" summer26 ", 15, NOW.plusSeconds(3600)));

        assertThat(response.code()).isEqualTo("SUMMER26");
        assertThat(response.active()).isTrue();
    }

    @Test
    void createExistingCodeIs409() {
        when(repository.existsById("SUMMER26")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new PromoCodeRequest("SUMMER26", 15, NOW.plusSeconds(3600))))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void validCodeReturnsDiscount() {
        when(repository.findById("SUMMER26")).thenReturn(Optional.of(promo("SUMMER26", NOW.plusSeconds(60), true)));

        assertThat(service.validate("summer26").discountPct()).isEqualTo(15);
    }

    @Test
    void expiredCodeIs410() {
        when(repository.findById("OLD")).thenReturn(Optional.of(promo("OLD", NOW.minusSeconds(60), true)));

        assertThatThrownBy(() -> service.validate("OLD")).isInstanceOf(GoneException.class);
    }

    @Test
    void unknownCodeIs404() {
        when(repository.findById("NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.validate("NOPE")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void deactivatedCodeIs410() {
        when(repository.findById("OFF")).thenReturn(Optional.of(promo("OFF", NOW.plusSeconds(60), false)));

        assertThatThrownBy(() -> service.validate("OFF")).isInstanceOf(GoneException.class);
    }

    @Test
    void listReturnsTheCodesFromTheRepository() {
        when(repository.findAll(any(Sort.class))).thenReturn(List.of(
                promo("B", NOW.plusSeconds(60), true), promo("A", NOW.plusSeconds(60), true)));

        assertThat(service.list()).extracting(PromoCodeResponse::code).containsExactly("B", "A");
    }
}
