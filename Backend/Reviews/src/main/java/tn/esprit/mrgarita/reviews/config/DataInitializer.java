package tn.esprit.mrgarita.reviews.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import tn.esprit.mrgarita.reviews.entity.WordLanguage;
import tn.esprit.mrgarita.reviews.repository.BadWordRepository;
import tn.esprit.mrgarita.reviews.repository.CriterionRepository;
import tn.esprit.mrgarita.reviews.service.CriterionService;
import tn.esprit.mrgarita.reviews.service.moderation.BadWordService;

import java.util.List;
import java.util.Map;

/** On the first start (empty tables), adds the default criteria and a starting list of forbidden words. */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private static final List<String> CRITERIA = List.of("Propreté", "Accueil", "Rapport qualité/prix", "Transport");

    private static final Map<WordLanguage, List<String>> BAD_WORDS = Map.of(
            WordLanguage.FR, List.of("con", "connard", "connasse", "salaud", "salope", "pute", "putain", "merde",
                    "encule", "batard", "abruti", "debile", "nique", "ntm", "fdp", "pd"),
            WordLanguage.EN, List.of("fuck", "fucking", "shit", "bitch", "asshole", "bastard", "dick", "cunt",
                    "motherfucker"),
            WordLanguage.TN, List.of("zebi", "zeby", "nayek", "nik", "miboun", "kahba", "9ahba", "khra", "za9"),
            WordLanguage.AR, List.of("زبي", "قحبة", "منيوك", "خرا"));

    private final CriterionRepository criterionRepository;
    private final BadWordRepository badWordRepository;
    private final CriterionService criterionService;
    private final BadWordService badWordService;

    @Override
    public void run(ApplicationArguments args) {
        if (criterionRepository.count() == 0) {
            CRITERIA.forEach(criterionService::createIfMissing);
            log.info("Added {} default criteria", CRITERIA.size());
        }
        if (badWordRepository.count() == 0) {
            BAD_WORDS.forEach((language, words) -> words.forEach(w -> badWordService.addIfMissing(w, language)));
            log.info("Added the starting list of forbidden words");
        }
    }
}
