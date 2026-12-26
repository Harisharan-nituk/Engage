package com.engage.delivery.adapter;

import com.engage.channel.document.ChannelConfigDocument;
import com.engage.channel.enums.ChannelProvider;
import com.engage.channel.enums.ChannelType;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.delivery.document.InAppMessageDocument;
import com.engage.delivery.dto.DeliveryResult;
import com.engage.delivery.repository.InAppMessageRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class InAppAdapter implements ChannelAdapter {

    private final InAppMessageRepository inAppMessageRepository;

    public InAppAdapter(InAppMessageRepository inAppMessageRepository) {
        this.inAppMessageRepository = inAppMessageRepository;
    }

    @Override
    public ChannelType channel() {
        return ChannelType.IN_APP;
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
            return DeliveryResult.failed(destination, "In-app delivery requires a stored customer");
        }
        InAppMessageDocument message = new InAppMessageDocument();
        message.setTenantId(profile.getTenantId());
        message.setMessageId("iam_" + UUID.randomUUID().toString().replace("-", ""));
        message.setCustomerId(profile.getCustomerId());
        message.setSourceId(sourceId);
        message.setTitle(subject == null || subject.isBlank() ? "Message" : subject);
        message.setBody(body);
        message.setRead(false);
        message.setDisplayType("INBOX");
        inAppMessageRepository.save(message);
        return DeliveryResult.sent(profile.getCustomerId(), message.getMessageId());
    }
}
