package tn.esprit.mrgarita.reviews.dto;

import tn.esprit.mrgarita.reviews.entity.WordLanguage;

public record BadWordResponse(Long id, String word, WordLanguage language) {
}
