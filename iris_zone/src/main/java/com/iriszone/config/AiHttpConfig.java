package com.iriszone.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

/**
 * Gives outbound AI calls explicit timeouts so a slow or hung Gemini request fails (and is rejected
 * as "verification unavailable") instead of tying up the citizen's request indefinitely.
 */
@Configuration
public class AiHttpConfig {
    @Bean
    RestClientCustomizer aiTimeouts(@Value("${ai.http.connect-timeout-ms:5000}") int connectMs,
                                    @Value("${ai.http.read-timeout-ms:45000}") int readMs) {
        return builder -> {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(connectMs);
            factory.setReadTimeout(readMs);
            builder.requestFactory(factory);
        };
    }
}
