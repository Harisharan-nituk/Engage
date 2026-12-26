package com.engage.delivery.adapter;

import com.engage.channel.document.ChannelConfigDocument;
import com.engage.channel.enums.ChannelProvider;
import com.engage.channel.enums.ChannelType;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.delivery.dto.DeliveryResult;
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
public class ApnsPushAdapter implements ChannelAdapter {

    private final ObjectMapper objectMapper;

    public ApnsPushAdapter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public ChannelType channel() {
        return ChannelType.PUSH;
    }

    @Override
    public ChannelProvider provider() {
        return ChannelProvider.APNS;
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
            String[] parts = (config.getEndpoint() == null ? "" : config.getEndpoint()).split(":");
            if (parts.length != 2) {
                return DeliveryResult.failed(destination, "APNS endpoint must be teamId:keyId");
            }
            String jwt = Jwts.builder()
                    .header().keyId(parts[1]).and()
                    .issuer(parts[0])
                    .issuedAt(Date.from(Instant.now()))
                    .signWith(privateKey(credential), Jwts.SIG.ES256)
                    .compact();
            String payload = objectMapper.writeValueAsString(Map.of(
                    "aps", Map.of("alert", Map.of(
                            "title", subject == null ? "" : subject,
                            "body", body == null ? "" : body
                    ))
            ));
            HttpResponse<String> response = HttpSupport.send(HttpSupport.request("https://api.push.apple.com/3/device/" + destination)
                    .header("authorization", "bearer " + jwt)
                    .header("apns-topic", config.getSenderIdentity())
                    .header("apns-push-type", "alert")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                String apnsId = response.headers().firstValue("apns-id").orElse("apns-accepted");
                return DeliveryResult.sent(destination, apnsId);
            }
            return DeliveryResult.failed(destination, "APNS returned " + response.statusCode() + ": " + HttpSupport.truncate(response.body()));
        } catch (Exception exception) {
            return DeliveryResult.failed(destination, HttpSupport.truncate(exception.getMessage()));
        }
    }

    private PrivateKey privateKey(String pem) throws Exception {
        String cleaned = pem.replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        return KeyFactory.getInstance("EC").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(cleaned)));
    }
}
