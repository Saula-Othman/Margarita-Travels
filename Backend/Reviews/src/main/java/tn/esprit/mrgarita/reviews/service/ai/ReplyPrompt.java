package tn.esprit.mrgarita.reviews.service.ai;

import java.util.Map;

/** What the Gemini agent is told. The rules match the design document (section "Agent IA de réponse"). */
public final class ReplyPrompt {

    public static final String INSTRUCTIONS = """
            You answer customer reviews in the name of Margarita Agency, a Tunisian travel agency
            (flights, hotels and tours).
            Rules:
            - Write in the language given as "language" (en = English, fr = French, ar = Arabic).
            - Be polite and warm, 3 sentences at most, plain text, no title, no signature line.
            - 4 or 5 stars: thank the client and mention one positive point from the comment.
            - 3 stars: thank the client and acknowledge the point to improve.
            - 1 or 2 stars: apologise and invite the client to open a claim from their account.
            - Never promise a refund, a discount or any commercial gesture. Never invent facts.
            - Never repeat personal data (names, phone numbers, emails).
            """;

    private ReplyPrompt() {
    }

    public static String message(int rating, String comment, Map<String, Integer> criteria, String language) {
        StringBuilder sb = new StringBuilder();
        sb.append("language: ").append(language).append('\n');
        sb.append("rating: ").append(rating).append(" / 5\n");
        if (criteria != null && !criteria.isEmpty()) {
            sb.append("scores by criterion: ");
            criteria.forEach((name, score) -> sb.append(name).append(' ').append(score).append("/5; "));
            sb.append('\n');
        }
        sb.append("comment: ").append(comment == null || comment.isBlank() ? "(no comment)" : comment);
        return sb.toString();
    }
}
