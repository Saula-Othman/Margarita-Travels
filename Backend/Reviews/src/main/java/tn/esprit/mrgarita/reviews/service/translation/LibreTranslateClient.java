package tn.esprit.mrgarita.reviews.service.translation;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * LibreTranslate, free and without key, running in Docker (port 5000).
 * POST /detect and POST /translate. Any failure gives an empty result, never an error for the reader.
 */
@Slf4j
@Component
public class LibreTranslateClient implements Translator {

    private final RestClient restClient;
    private final String apiKey;
    private final boolean enabled;

    public LibreTranslateClient(@Value("${libretranslate.url:http://localhost:5000}") String url,
                                @Value("${libretranslate.api-key:}") String apiKey,
                                @Value("${libretranslate.enabled:true}") boolean enabled) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = RestClient.builder().baseUrl(url).requestFactory(factory).build();
        this.apiKey = apiKey;
        this.enabled = enabled && url != null && !url.isBlank();
    }

    @Override
    public Optional<String> detect(String text) {
        if (!enabled || text == null || text.isBlank()) {
            return Optional.empty();
        }
        try {
            List<?> answer = restClient.post().uri("/detect").contentType(MediaType.APPLICATION_JSON)
                    .body(body(Map.of("q", text))).retrieve().body(List.class);
            if (answer != null && !answer.isEmpty() && answer.get(0) instanceof Map<?, ?> best
                    && best.get("language") instanceof String language) {
                return Optional.of(language);
            }
        } catch (RestClientException ex) {
            log.warn("LibreTranslate detect failed: {}", ex.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public Optional<String> translate(String text, String source, String target) {
        if (!enabled || text == null || text.isBlank()) {
            return Optional.empty();
        }
        try {
            Map<?, ?> answer = restClient.post().uri("/translate").contentType(MediaType.APPLICATION_JSON)
                    .body(body(Map.of("q", text, "source", source == null ? "auto" : source,
                            "target", target, "format", "text")))
                    .retrieve().body(Map.class);
            if (answer != null && answer.get("translatedText") instanceof String translated) {
                return Optional.of(translated);
            }
        } catch (RestClientException ex) {
            log.warn("LibreTranslate translate failed: {}", ex.getMessage());
        }
        return Optional.empty();
    }

    private Map<String, Object> body(Map<String, Object> values) {
        Map<String, Object> body = new HashMap<>(values);
        if (apiKey != null && !apiKey.isBlank()) {
            body.put("api_key", apiKey);
        }
        return body;
    }
}
