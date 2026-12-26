package tn.esprit.mrgarita.booking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.UuidGenerator;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "cancellation_policies")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CancellationPolicy {

    @Id
    @UuidGenerator
    @Column(updatable = false, nullable = false, length = 36)
    private String id;

    @Column(nullable = false)
    private Integer deadlineHours;

    @Column(nullable = false)
    private Integer refundPercent;

    @OneToMany(mappedBy = "cancellationPolicy", fetch = FetchType.LAZY)
    @ToString.Exclude
    @Builder.Default
    private List<Booking> bookings = new ArrayList<>();
}
