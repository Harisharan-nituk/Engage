package com.engage.delivery.adapter;

import com.engage.channel.document.ChannelConfigDocument;
import com.engage.channel.enums.ChannelProvider;
import com.engage.channel.enums.ChannelType;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.delivery.dto.DeliveryResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

@Component
public class SendGridEmailAdapter implements ChannelAdapter {

    private final ObjectMapper objectMapper;

    public SendGridEmailAdapter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public ChannelType channel() {
        return ChannelType.EMAIL;
    }

    @Override
    public ChannelProvider provider() {
        return ChannelProvider.SENDGRID;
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
            return DeliveryResult.failed(destination, "Customer has no email address");
        }
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "personalizations", List.of(Map.of("to", List.of(Map.of("email", destination)))),
                    "from", Map.of("email", config.getSenderIdentity()),
                    "subject", subject == null ? "" : subject,
                    "content", List.of(Map.of(
                            "type", body != null && body.startsWith("<!DOCTYPE html>") ? "text/html" : "text/plain",
                            "value", body == null ? "" : body
                    ))
            ));
            HttpResponse<String> response = HttpSupport.send(HttpSupport.request("https://api.sendgrid.com/v3/mail/send")
                    .header("Authorization", "Bearer " + credential)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                String messageId = response.headers().firstValue("X-Message-Id").orElse("sendgrid-accepted");
                return DeliveryResult.sent(destination, messageId);
            }
            return DeliveryResult.failed(destination, "SendGrid returned " + response.statusCode() + ": " + HttpSupport.truncate(response.body()));
        } catch (Exception exception) {
            return DeliveryResult.failed(destination, HttpSupport.truncate(exception.getMessage()));
        }
    }
}
