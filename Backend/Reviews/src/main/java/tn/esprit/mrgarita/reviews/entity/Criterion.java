package tn.esprit.mrgarita.reviews.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A rating criterion: Cleanliness, Welcome, Value for money, Transport. Managed by the ADMIN. */
@Entity
@Table(name = "criteria")
@Getter
@Setter
@NoArgsConstructor
public class Criterion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String name;

    /** A disabled criterion is not offered any more, but its old scores stay. */
    @Column(nullable = false)
    private boolean active = true;

    public Criterion(String name) {
        this.name = name;
    }
}
