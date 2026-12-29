package com.example.ebankbot.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.time.Instant;

/** Service token of the chatbot (role BOT), kept until shortly before it expires. */
@Component
public class BotToken {
    private final RestClient http = RestClient.create();
    private final String url;
    private final String clientSecret;
    private String token;
    private Instant renewAt = Instant.MIN;

    public BotToken(@Value("${keycloak.token-url}") String url,
                    @Value("${keycloak.client-secret}") String clientSecret) {
        this.url = url;
        this.clientSecret = clientSecret;
    }

    public synchronized String get() {
        if (Instant.now().isAfter(renewAt)) {
            var form = new LinkedMultiValueMap<String, String>();
            form.add("grant_type", "client_credentials");
            form.add("client_id", "ebank-bot");
            form.add("client_secret", clientSecret);
            JsonNode answer = http.post().uri(url)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
                    .retrieve().body(JsonNode.class);
            token = answer.path("access_token").asString();
            renewAt = Instant.now().plusSeconds(answer.path("expires_in").asInt() - 30L);
        }
        return token;
    }
}
