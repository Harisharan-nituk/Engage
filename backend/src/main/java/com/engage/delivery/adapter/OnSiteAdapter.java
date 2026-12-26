package com.engage.delivery.adapter;

import com.engage.channel.document.ChannelConfigDocument;
import com.engage.channel.enums.ChannelProvider;
import com.engage.channel.enums.ChannelType;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.delivery.document.OnSiteMessageDocument;
import com.engage.delivery.dto.DeliveryResult;
import com.engage.delivery.repository.OnSiteMessageRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class OnSiteAdapter implements ChannelAdapter {

    private final OnSiteMessageRepository onSiteMessageRepository;

    public OnSiteAdapter(OnSiteMessageRepository onSiteMessageRepository) {
        this.onSiteMessageRepository = onSiteMessageRepository;
    }

    @Override
    public ChannelType channel() {
        return ChannelType.ON_SITE;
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
            return DeliveryResult.failed(destination, "On-site delivery requires a stored customer");
        }
        OnSiteMessageDocument message = new OnSiteMessageDocument();
        message.setTenantId(profile.getTenantId());
        message.setMessageId("ons_" + UUID.randomUUID().toString().replace("-", ""));
        message.setCustomerId(profile.getCustomerId());
        message.setSourceId(sourceId);
        message.setTitle(subject == null || subject.isBlank() ? "On-site message" : subject);
        message.setBody(body);
        message.setDismissed(false);
        onSiteMessageRepository.save(message);
        return DeliveryResult.sent(profile.getCustomerId(), message.getMessageId());
    }
}
