package tn.esprit.mrgarita.reviews.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** The Gemini agent answers in the background: the client does not wait for it. */
@Configuration
@EnableAsync
public class AsyncConfig {
}
