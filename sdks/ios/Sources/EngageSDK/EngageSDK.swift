import Foundation
#if canImport(UserNotifications)
import UserNotifications
#endif

public struct EngageCustomer: Sendable {
    public var customerId: String?
    public var externalId: String?
    public var anonymousId: String?
    public var email: String?
    public var phone: String?
    public var firstName: String?
    public var lastName: String?
    public var language: String?

    public init(
        customerId: String? = nil,
        externalId: String? = nil,
        anonymousId: String? = nil,
        email: String? = nil,
        phone: String? = nil,
        firstName: String? = nil,
        lastName: String? = nil,
        language: String? = nil
    ) {
        self.customerId = customerId
        self.externalId = externalId
        self.anonymousId = anonymousId
        self.email = email
        self.phone = phone
        self.firstName = firstName
        self.lastName = lastName
        self.language = language
    }
}

public struct EngagePushMessage: Sendable {
    public var title: String
    public var body: String
    public var payload: [String: String]
}

public enum EngageSDKError: Error {
    case notIdentified
    case requestFailed(String)
}

public final class EngageSDK: @unchecked Sendable {
    public static let shared = EngageSDK()

    private var baseUrl: String = "http://localhost:8080"
    private var apiKey: String = ""
    private var customerId: String?
    private var platform: String = "IOS"
    public private(set) var lastReceivedPush: EngagePushMessage?

    public init() {}

    public func initialize(apiKey: String, baseUrl: String = "http://localhost:8080", platform: String = "IOS") {
        self.apiKey = apiKey
        self.baseUrl = baseUrl.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        self.platform = platform
    }

    public func identifiedCustomerId() -> String? {
        customerId
    }

    @discardableResult
    public func identify(_ customer: EngageCustomer) async throws -> String {
        var body: [String: Any] = [:]
        if let customerId { body["customerId"] = customerId }
        if let value = customer.customerId { body["customerId"] = value }
        if let value = customer.externalId { body["externalId"] = value }
        if let value = customer.anonymousId { body["anonymousId"] = value }
        if let value = customer.email { body["email"] = value }
        if let value = customer.phone { body["phone"] = value }
        if let value = customer.firstName { body["firstName"] = value }
        if let value = customer.lastName { body["lastName"] = value }
        if let value = customer.language { body["language"] = value }
        let payload = try await request(method: "POST", path: "/api/v1/sdk/identify", json: body)
        guard let data = payload["data"] as? [String: Any],
              let profile = data["customer"] as? [String: Any],
              let id = profile["customerId"] as? String else {
            throw EngageSDKError.requestFailed(payload["message"] as? String ?? "Identify did not return a customer")
        }
        customerId = id
        return id
    }

    public func track(_ eventName: String, properties: [String: Any] = [:]) async throws {
        var body: [String: Any] = [
            "eventName": eventName,
            "platform": platform,
            "source": "MOBILE_SDK",
            "properties": properties
        ]
        if let customerId { body["customerId"] = customerId }
        _ = try await request(method: "POST", path: "/api/v1/sdk/events", json: body)
    }

    public func registerPushToken(_ token: String) async throws {
        guard let customerId else { throw EngageSDKError.notIdentified }
        _ = try await request(
            method: "PUT",
            path: "/api/v1/sdk/push",
            json: [
                "customerId": customerId,
                "pushToken": token,
                "platform": platform
            ]
        )
        try await track("Push Token Registered", properties: ["platform": platform])
    }

    public func inbox() async throws -> [[String: Any]] {
        guard let customerId else { throw EngageSDKError.notIdentified }
        let payload = try await request(method: "GET", path: "/api/v1/sdk/inbox?customerId=\(customerId.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? customerId)", json: nil)
        return payload["data"] as? [[String: Any]] ?? []
    }

    @discardableResult
    public func receivePush(userInfo: [AnyHashable: Any]) async throws -> EngagePushMessage {
        let aps = userInfo["aps"] as? [String: Any]
        let alert = aps?["alert"]
        var title = ""
        var body = ""
        if let text = alert as? String {
            body = text
        } else if let alertMap = alert as? [String: Any] {
            title = alertMap["title"] as? String ?? ""
            body = alertMap["body"] as? String ?? ""
        }
        if title.isEmpty { title = stringValue(userInfo["title"]) }
        if body.isEmpty { body = stringValue(userInfo["body"]) }
        var payload: [String: String] = [:]
        for (key, value) in userInfo {
            payload[String(describing: key)] = String(describing: value)
        }
        let message = EngagePushMessage(title: title, body: body, payload: payload)
        lastReceivedPush = message
        try await track("Push Received", properties: ["title": title, "body": body, "platform": platform])
        return message
    }

    public func openPush(userInfo: [AnyHashable: Any]) async throws -> EngagePushMessage {
        let message = try await receivePush(userInfo: userInfo)
        try await track("Push Opened", properties: ["title": message.title, "body": message.body, "platform": platform])
        return message
    }

#if canImport(UserNotifications)
    public func notificationUserInfo(from notification: UNNotification) -> [AnyHashable: Any] {
        notification.request.content.userInfo
    }
#endif

    private func stringValue(_ value: Any?) -> String {
        if let text = value as? String { return text }
        if let value { return String(describing: value) }
        return ""
    }

    private func request(method: String, path: String, json: [String: Any]?) async throws -> [String: Any] {
        guard let url = URL(string: baseUrl + path) else {
            throw EngageSDKError.requestFailed("Invalid URL")
        }
        var request = URLRequest(url: url)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.setValue(apiKey, forHTTPHeaderField: "X-Api-Key")
        if let json {
            request.httpBody = try JSONSerialization.data(withJSONObject: json)
        }
        let (data, response) = try await URLSession.shared.data(for: request)
        let http = response as? HTTPURLResponse
        let payload = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] ?? [:]
        let ok = http.map { (200...299).contains($0.statusCode) } ?? false
        if !ok {
            throw EngageSDKError.requestFailed(payload["message"] as? String ?? "Request failed")
        }
        return payload
    }
}
