import EngageSDK
import Foundation

@main
struct EngageSDKCheck {
    static func main() async {
        let args = CommandLine.arguments
        guard args.count >= 4 else {
            fputs("usage: EngageSDKCheck <baseUrl> <apiKey> <email>\n", stderr)
            exit(2)
        }
        let sdk = EngageSDK()
        sdk.initialize(apiKey: args[2], baseUrl: args[1], platform: "IOS")
        do {
            let customerId = try await sdk.identify(EngageCustomer(anonymousId: "ios-anon-1", email: args[3], firstName: "Isha"))
            try await sdk.track("App Opened", properties: ["screen": "home"])
            try await sdk.registerPushToken("ios-push-token-" + customerId)
            let message = try await sdk.receivePush(userInfo: [
                "aps": ["alert": ["title": "Order packed", "body": "Your tea is ready"]],
                "campaignId": "cmp_check"
            ])
            let inbox = try await sdk.inbox()
            print("customerId=\(customerId)")
            print("pushTitle=\(message.title)")
            print("inboxCount=\(inbox.count)")
            print("ok=true")
        } catch {
            fputs("sdk-check-failed \(error)\n", stderr)
            exit(1)
        }
    }
}
