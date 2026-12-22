package tn.esprit.mrgarita.margeritacataloge.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "destination", uniqueConstraints = @UniqueConstraint(columnNames = {"country", "city"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Destination {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String country;

    @Column(nullable = false)
    private String city;

    /** Keycloak ID of the user who created it. No foreign key: User is another service. */
    @Column(name = "user_id", nullable = false)
    private String userId;

    @OneToMany(mappedBy = "destination")
    @Builder.Default
    private List<Offer> offers = new ArrayList<>();
}
