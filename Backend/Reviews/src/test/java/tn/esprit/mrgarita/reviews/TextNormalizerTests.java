package tn.esprit.mrgarita.reviews;

import org.junit.jupiter.api.Test;
import tn.esprit.mrgarita.reviews.service.moderation.TextNormalizer;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextNormalizerTests {

    private static boolean finds(String text, String badWord) {
        return TextNormalizer.candidates(text).contains(TextNormalizer.normalizeWord(badWord));
    }

    @Test
    void wordsAreStoredWithoutCaseAccentsOrRepeatedLetters() {
        assertEquals("debile", TextNormalizer.normalizeWord("Débile"));
        assertEquals("nul", TextNormalizer.normalizeWord("NUUUUL"));
        assertEquals("conard", TextNormalizer.normalizeWord("connard"));
    }

    @Test
    void tricksAreFound() {
        assertTrue(finds("Le guide est un c0nn4rd", "connard"));
        assertTrue(finds("hôtel de M.E.R.D.E", "merde"));
        assertTrue(finds("vraiment d é b i l e ce séjour", "debile"));
        assertTrue(finds("Shiiiit!!!", "shit"));
        assertTrue(finds("ya 9ahba", "9ahba"));
    }

    @Test
    void aBadWordInsideANormalWordIsNotAMatch() {
        assertFalse(finds("Merci pour le contact rapide", "con"));
        Set<String> words = TextNormalizer.candidates("Très bon séjour, je recommande");
        assertFalse(words.contains(TextNormalizer.normalizeWord("con")));
    }

    @Test
    void emptyTextGivesNothing() {
        assertTrue(TextNormalizer.candidates(null).isEmpty());
        assertTrue(TextNormalizer.candidates("   ").isEmpty());
    }
}
