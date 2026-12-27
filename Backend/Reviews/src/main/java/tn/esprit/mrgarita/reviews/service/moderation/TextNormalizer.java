package tn.esprit.mrgarita.reviews.service.moderation;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Turns a text into comparable words, so that the filter cannot be tricked:
 * "Débile" = "debile", "c0nn4rd" = "connard", "nuuuul" = "nul", "c.o.n" = "con", "c o n" = "con".
 * Each word is compared whole: "con" inside "contact" is not a match.
 */
public final class TextNormalizer {

    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NOT_LETTER_OR_DIGIT = Pattern.compile("[^\\p{L}\\p{N}]");
    private static final Pattern REPEATED = Pattern.compile("(.)\\1+");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private TextNormalizer() {
    }

    /** The form a forbidden word is stored in: lower case, no accents, no symbols, no repeated letters. */
    public static String normalizeWord(String word) {
        if (word == null) {
            return "";
        }
        String s = Normalizer.normalize(word.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        s = MARKS.matcher(s).replaceAll("");
        s = NOT_LETTER_OR_DIGIT.matcher(s).replaceAll("");
        return REPEATED.matcher(s).replaceAll("$1");
    }

    /** Same, after reading digits and symbols as letters: 0=o 1=i 3=e 4=a @=a 5=s $=s 7=t. */
    public static String normalizeLeet(String word) {
        if (word == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(word.length());
        for (char c : word.toLowerCase(Locale.ROOT).toCharArray()) {
            sb.append(switch (c) {
                case '0' -> 'o';
                case '1', '!' -> 'i';
                case '3' -> 'e';
                case '4', '@' -> 'a';
                case '5', '$' -> 's';
                case '7' -> 't';
                default -> c;
            });
        }
        return normalizeWord(sb.toString());
    }

    /**
     * Every form to compare with the list: each word in its two forms, plus the words made of
     * single letters separated by spaces ("c o n" gives "con").
     */
    public static Set<String> candidates(String text) {
        Set<String> result = new LinkedHashSet<>();
        if (text == null || text.isBlank()) {
            return result;
        }
        List<String> letters = new ArrayList<>();
        for (String token : SPACES.split(text.trim())) {
            String plain = normalizeWord(token);
            String leet = normalizeLeet(token);
            if (!plain.isEmpty()) {
                result.add(plain);
            }
            if (!leet.isEmpty()) {
                result.add(leet);
            }
            if (leet.length() == 1) {
                letters.add(leet);
            } else {
                addJoined(letters, result);
            }
        }
        addJoined(letters, result);
        return result;
    }

    private static void addJoined(List<String> letters, Set<String> result) {
        if (letters.size() > 1) {
            result.add(normalizeWord(String.join("", letters)));
        }
        letters.clear();
    }
}
