package tn.esprit.mrgarita.reviews.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.mrgarita.reviews.entity.BadWord;

import java.util.List;

public interface BadWordRepository extends JpaRepository<BadWord, Long> {

    boolean existsByWord(String word);

    List<BadWord> findAllByOrderByLanguageAscWordAsc();
}
