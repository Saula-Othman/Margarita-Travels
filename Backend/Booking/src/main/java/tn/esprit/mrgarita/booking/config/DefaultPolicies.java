package tn.esprit.mrgarita.booking.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.booking.entity.CancellationPolicy;
import tn.esprit.mrgarita.booking.repository.CancellationPolicyRepository;

import java.util.List;

/**
 * A booking needs a cancellation policy, so an empty database gets three of them at the first start.
 * To start empty: booking.default-policies=false
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "booking.default-policies", matchIfMissing = true)
public class DefaultPolicies implements ApplicationRunner {

    private final CancellationPolicyRepository policies;

    @Override
    public void run(ApplicationArguments args) {
        if (policies.count() == 0) {
            policies.saveAll(List.of(policy(168, 100), policy(72, 50), policy(24, 25)));
        }
    }

    private static CancellationPolicy policy(int deadlineHours, int refundPercent) {
        return CancellationPolicy.builder().deadlineHours(deadlineHours).refundPercent(refundPercent).build();
    }
}
