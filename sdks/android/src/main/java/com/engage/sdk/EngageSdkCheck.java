package com.engage.sdk;

import java.util.Map;

public final class EngageSdkCheck {
    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            System.err.println("usage: EngageSdkCheck <baseUrl> <apiKey> <email>");
            System.exit(2);
        }
        EngageSdk sdk = new EngageSdk();
        sdk.initialize(args[1], args[0]);
        EngageSdk.EngageCustomer customer = new EngageSdk.EngageCustomer();
        customer.email = args[2];
        customer.firstName = "Arjun";
        customer.anonymousId = "android-anon-1";
        String customerId = sdk.identify(customer);
        sdk.track("App Opened", Map.of("screen", "home"));
        sdk.registerPushToken("android-push-token-" + customerId);
        EngageSdk.EngagePushMessage message = sdk.receivePush(Map.of(
                "title", "Order packed",
                "body", "Your tea is ready",
                "campaignId", "cmp_check"
        ));
        System.out.println("customerId=" + customerId);
        System.out.println("pushTitle=" + message.title);
        System.out.println("inboxCount=" + sdk.inbox().size());
        System.out.println("ok=true");
    }
}
