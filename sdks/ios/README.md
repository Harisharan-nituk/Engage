# Engage iOS SDK

Native client for identify, event tracking, push-token registration, inbox, and incoming push payloads. Calls `/api/v1/sdk/*` with `X-Api-Key`.

```swift
let engage = EngageSDK()
engage.initialize(apiKey: "eng_...", baseUrl: "http://localhost:8080")
let customerId = try await engage.identify(EngageCustomer(email: "riya@shop.test"))
try await engage.track("App Opened")
try await engage.registerPushToken(deviceToken)
try await engage.receivePush(userInfo: notification.request.content.userInfo)
```

The host app still requests notification permission and registers with APNs. Push send happens on the server only when FCM or APNs credentials and a stored device token exist.

On this Mac, compile and run the macOS check target:

```bash
cd sdks/ios
swift run EngageSDKCheck http://localhost:8080 <apiKey> customer@shop.test
```

An iPhone app build needs Xcode and the iOS SDK, which are not installed on this machine.
