# Engage Android SDK

Native Java client for identify, event tracking, push-token registration, inbox, and incoming FCM data messages. Calls `/api/v1/sdk/*` with `X-Api-Key`.

```java
EngageSdk engage = new EngageSdk();
engage.initialize("eng_...", "http://localhost:8080");
EngageSdk.EngageCustomer customer = new EngageSdk.EngageCustomer();
customer.email = "riya@shop.test";
String customerId = engage.identify(customer);
engage.track("App Opened", Map.of("screen", "home"));
engage.registerPushToken(fcmToken);
engage.receivePush(remoteMessage.getData());
```

The host app still obtains the FCM token from Firebase. Push send happens on the server only when FCM credentials and a stored device token exist.

`HttpURLConnection` is used so the same source compiles on the JVM and on Android.

```bash
javac -d /tmp/engage-android-sdk sdks/android/src/main/java/com/engage/sdk/*.java
java -cp /tmp/engage-android-sdk com.engage.sdk.EngageSdkCheck http://localhost:8080 <apiKey> customer@shop.test
```

An APK build needs the Android SDK, which is not installed on this machine.
