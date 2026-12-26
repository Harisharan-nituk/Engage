package com.engage.delivery.adapter;

import com.engage.channel.document.ChannelConfigDocument;
import com.engage.channel.enums.ChannelProvider;
import com.engage.channel.enums.ChannelType;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.delivery.dto.DeliveryResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import org.springframework.stereotype.Component;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Map;

@Component
public class FcmPushAdapter implements ChannelAdapter {

    private final ObjectMapper objectMapper;

    public FcmPushAdapter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public ChannelType channel() {
        return ChannelType.PUSH;
    }

    @Override
    public ChannelProvider provider() {
        return ChannelProvider.FCM;
    }

    @Override
    public DeliveryResult send(
            ChannelConfigDocument config,
            String credential,
            CustomerProfileDocument profile,
            String destination,
            String subject,
            String body,
            String sourceId
    ) {
        if (destination == null || destination.isBlank()) {
            return DeliveryResult.failed(destination, "Customer has no push token");
        }
        try {
            JsonNode account = objectMapper.readTree(credential);
            String projectId = config.getSenderIdentity() == null || config.getSenderIdentity().isBlank()
                    ? account.path("project_id").asText()
                    : config.getSenderIdentity();
            String accessToken = accessToken(account);
            String payload = objectMapper.writeValueAsString(Map.of(
                    "message", Map.of(
                            "token", destination,
                            "notification", Map.of(
                                    "title", subject == null ? "" : subject,
                                    "body", body == null ? "" : body
                            )
                    )
            ));
            HttpResponse<String> response = HttpSupport.send(HttpSupport.request(
                            "https://fcm.googleapis.com/v1/projects/" + projectId + "/messages:send")
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build());
            JsonNode json = objectMapper.readTree(response.body() == null || response.body().isBlank() ? "{}" : response.body());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return DeliveryResult.sent(destination, json.path("name").asText("fcm-accepted"));
            }
            return DeliveryResult.failed(destination, "FCM returned " + response.statusCode() + ": " + HttpSupport.truncate(response.body()));
        } catch (Exception exception) {
            return DeliveryResult.failed(destination, HttpSupport.truncate(exception.getMessage()));
        }
    }

    private String accessToken(JsonNode account) throws Exception {
        Instant now = Instant.now();
        String assertion = Jwts.builder()
                .issuer(account.path("client_email").asText())
                .claim("scope", "https://www.googleapis.com/auth/firebase.messaging")
                .audience().add("https://oauth2.googleapis.com/token").and()
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(3600)))
                .signWith(privateKey(account.path("private_key").asText()), Jwts.SIG.RS256)
                .compact();
        HttpResponse<String> response = HttpSupport.send(HttpSupport.request("https://oauth2.googleapis.com/token")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(HttpSupport.form(Map.of(
                        "grant_type", "urn:ietf:params:oauth:grant-type:jwt-bearer",
                        "assertion", assertion
                ))))
                .build());
        JsonNode json = objectMapper.readTree(response.body());
        if (response.statusCode() >= 300 || json.path("access_token").asText().isBlank()) {
            throw new IllegalStateException("FCM token exchange failed: " + HttpSupport.truncate(response.body()));
        }
        return json.path("access_token").asText();
    }

    private PrivateKey privateKey(String pem) throws Exception {
        String cleaned = pem.replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(cleaned)));
    }
}
