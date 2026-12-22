package tn.esprit.mrgarita.margeritacataloge.repository;

import tn.esprit.mrgarita.margeritacataloge.entity.Destination;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DestinationRepository extends JpaRepository<Destination, Long> {

    boolean existsByCountryIgnoreCaseAndCityIgnoreCase(String country, String city);

    boolean existsByCountryIgnoreCaseAndCityIgnoreCaseAndIdNot(String country, String city, Long id);
}
