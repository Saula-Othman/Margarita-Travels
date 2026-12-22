package tn.esprit.mrgarita.user.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Profile of a Keycloak user. Password and roles stay in Keycloak, never here.
 */
@Entity
@Table(name = "user_profile")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Keycloak ID (claim "sub" of the token). The other services store this value as userId. */
    @Column(name = "user_id", nullable = false, unique = true, updatable = false)
    private String userId;

    /** Copied from the token. It is changed in Keycloak, not here. */
    private String email;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    private String phone;

    private String address;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
