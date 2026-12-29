package com.example.relevesservice.ebank;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

/** Asks Keycloak for a token with the role BATCH. */
@Component
public class BatchToken {
    private final RestClient http = RestClient.create();
    private final String url;
    private final String clientSecret;

    public BatchToken(@Value("${keycloak.token-url}") String url,
                      @Value("${keycloak.client-secret}") String clientSecret) {
        this.url = url;
        this.clientSecret = clientSecret;
    }

    public String authorization() {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", "ebank-batch");
        form.add("client_secret", clientSecret);
        JsonNode answer = http.post().uri(url)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
                .retrieve().body(JsonNode.class);
        return "Bearer " + answer.path("access_token").asString();
    }
}
