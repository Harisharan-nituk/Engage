package com.engage.delivery.adapter;

import com.engage.channel.document.ChannelConfigDocument;
import com.engage.channel.enums.ChannelProvider;
import com.engage.channel.enums.ChannelType;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.delivery.dto.DeliveryResult;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import nl.martijndwars.webpush.Subscription;
import org.apache.http.HttpResponse;
import org.springframework.stereotype.Component;

@Component
public class WebPushAdapter implements ChannelAdapter {

    @Override
    public ChannelType channel() {
        return ChannelType.WEB_PUSH;
    }

    @Override
    public ChannelProvider provider() {
        return ChannelProvider.VAPID;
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
        if (profile == null
                || blank(profile.getWebPushEndpoint())
                || blank(profile.getWebPushP256dh())
                || blank(profile.getWebPushAuth())) {
            return DeliveryResult.failed(destination, "Customer has no web push subscription");
        }
        try {
            PushService pushService = new PushService(config.getSenderIdentity(), credential, "mailto:noreply@engage.local");
            Subscription subscription = new Subscription(
                    profile.getWebPushEndpoint(),
                    new Subscription.Keys(profile.getWebPushP256dh(), profile.getWebPushAuth())
            );
            String payload = "{\"title\":\"" + escape(subject) + "\",\"body\":\"" + escape(body) + "\"}";
            HttpResponse response = pushService.send(new Notification(subscription, payload));
            int status = response.getStatusLine().getStatusCode();
            if (status >= 200 && status < 300) {
                return DeliveryResult.sent(profile.getWebPushEndpoint(), "web-push-" + status);
            }
            return DeliveryResult.failed(profile.getWebPushEndpoint(), "Web push returned " + status);
        } catch (Exception exception) {
            return DeliveryResult.failed(destination, HttpSupport.truncate(exception.getMessage()));
        }
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }
}
