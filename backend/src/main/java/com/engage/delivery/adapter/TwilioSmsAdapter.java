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
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

@Component
public class TwilioSmsAdapter implements ChannelAdapter {

    private final ObjectMapper objectMapper;

    public TwilioSmsAdapter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public ChannelType channel() {
        return ChannelType.SMS;
    }

    @Override
    public ChannelProvider provider() {
        return ChannelProvider.TWILIO;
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
        String accountSid = config.getEndpoint();
        if (accountSid == null || accountSid.isBlank()) {
            return DeliveryResult.failed(destination, "Twilio account SID is missing");
        }
        try {
            String auth = Base64.getEncoder().encodeToString((accountSid + ":" + credential).getBytes(StandardCharsets.UTF_8));
            HttpResponse<String> response = HttpSupport.send(HttpSupport.request(
                            "https://api.twilio.com/2010-04-01/Accounts/" + accountSid + "/Messages.json")
                    .header("Authorization", "Basic " + auth)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(HttpSupport.form(Map.of(
                            "To", destination,
                            "From", config.getSenderIdentity(),
                            "Body", body == null ? "" : body
                    ))))
                    .build());
            JsonNode json = objectMapper.readTree(response.body() == null || response.body().isBlank() ? "{}" : response.body());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return DeliveryResult.sent(destination, json.path("sid").asText("twilio-accepted"));
            }
            return DeliveryResult.failed(destination, "Twilio returned " + response.statusCode() + ": " + HttpSupport.truncate(response.body()));
        } catch (Exception exception) {
            return DeliveryResult.failed(destination, HttpSupport.truncate(exception.getMessage()));
        }
    }
}
