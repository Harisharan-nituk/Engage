package com.engage.delivery.adapter;

import com.engage.channel.document.ChannelConfigDocument;
import com.engage.channel.enums.ChannelProvider;
import com.engage.channel.enums.ChannelType;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.delivery.document.CardMessageDocument;
import com.engage.delivery.dto.DeliveryResult;
import com.engage.delivery.repository.CardMessageRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CardsAdapter implements ChannelAdapter {

    private final CardMessageRepository cardMessageRepository;

    public CardsAdapter(CardMessageRepository cardMessageRepository) {
        this.cardMessageRepository = cardMessageRepository;
    }

    @Override
    public ChannelType channel() {
        return ChannelType.CARDS;
    }

    @Override
    public ChannelProvider provider() {
        return ChannelProvider.INTERNAL;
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
        if (profile == null || profile.getCustomerId() == null) {
            return DeliveryResult.failed(destination, "Cards delivery requires a stored customer");
        }
        CardMessageDocument message = new CardMessageDocument();
        message.setTenantId(profile.getTenantId());
        message.setMessageId("crd_" + UUID.randomUUID().toString().replace("-", ""));
        message.setCustomerId(profile.getCustomerId());
        message.setSourceId(sourceId);
        message.setTitle(subject == null || subject.isBlank() ? "Card" : subject);
        message.setBody(body);
        message.setDismissed(false);
        cardMessageRepository.save(message);
        return DeliveryResult.sent(profile.getCustomerId(), message.getMessageId());
    }
}
