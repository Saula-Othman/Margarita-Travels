package tn.esprit.mrgarita.reviews.service.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Google Gemini, called with POST {url}/models/{model}:generateContent.
 * The key comes from the GEMINI_API_KEY environment variable, never from Git.
 * Without a key, or when the free daily quota is used up, it answers empty.
 */
@Slf4j
@Component
public class GeminiClient implements ReplyGenerator {

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public GeminiClient(@Value("${gemini.url:https://generativelanguage.googleapis.com/v1beta}") String url,
                        @Value("${gemini.api-key:}") String apiKey,
                        @Value("${gemini.model:gemini-flash-latest}") String model) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder().baseUrl(url).requestFactory(factory).build();
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public Optional<String> generate(String instructions, String message) {
        if (apiKey == null || apiKey.isBlank()) {
            log.info("No Gemini key (GEMINI_API_KEY): the AI reply is skipped");
            return Optional.empty();
        }
        Map<String, Object> body = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", instructions))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", message)))),
                "generationConfig", Map.of("temperature", 0.4, "maxOutputTokens", 300));
        try {
            Map<?, ?> answer = restClient.post()
                    .uri("/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            return firstText(answer);
        } catch (RestClientException ex) {
            log.warn("Gemini did not answer: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    /** candidates[0].content.parts[*].text */
    static Optional<String> firstText(Map<?, ?> answer) {
        if (answer == null || !(answer.get("candidates") instanceof List<?> candidates) || candidates.isEmpty()
                || !(candidates.get(0) instanceof Map<?, ?> candidate)
                || !(candidate.get("content") instanceof Map<?, ?> content)
                || !(content.get("parts") instanceof List<?> parts)) {
            return Optional.empty();
        }
        StringBuilder text = new StringBuilder();
        for (Object part : parts) {
            if (part instanceof Map<?, ?> p && p.get("text") instanceof String t) {
                text.append(t);
            }
        }
        String result = text.toString().trim();
        return result.isEmpty() ? Optional.empty() : Optional.of(result);
    }
}
