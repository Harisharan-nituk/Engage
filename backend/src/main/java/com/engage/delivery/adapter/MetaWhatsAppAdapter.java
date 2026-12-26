package com.engage.delivery.adapter;

import com.engage.channel.document.ChannelConfigDocument;
import com.engage.channel.enums.ChannelProvider;
import com.engage.channel.enums.ChannelType;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.delivery.dto.DeliveryResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

@Component
public class MetaWhatsAppAdapter implements ChannelAdapter {

    private final ObjectMapper objectMapper;

    public MetaWhatsAppAdapter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public ChannelType channel() {
        return ChannelType.WHATSAPP;
    }

    @Override
    public ChannelProvider provider() {
        return ChannelProvider.META;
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
            return DeliveryResult.failed(destination, "Customer has no phone number");
        }
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "messaging_product", "whatsapp",
                    "to", destination.replaceAll("[^0-9]", ""),
                    "type", "text",
                    "text", Map.of("body", body == null ? "" : body)
            ));
            HttpResponse<String> response = HttpSupport.send(HttpSupport.request(
                            "https://graph.facebook.com/v21.0/" + config.getSenderIdentity() + "/messages")
                    .header("Authorization", "Bearer " + credential)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build());
            JsonNode json = objectMapper.readTree(response.body() == null || response.body().isBlank() ? "{}" : response.body());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                String id = json.path("messages").path(0).path("id").asText("meta-accepted");
                return DeliveryResult.sent(destination, id);
            }
            return DeliveryResult.failed(destination, "Meta returned " + response.statusCode() + ": " + HttpSupport.truncate(response.body()));
        } catch (Exception exception) {
            return DeliveryResult.failed(destination, HttpSupport.truncate(exception.getMessage()));
        }
    }
}
