package com.engage.sdk;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Native Android client. Uses HttpURLConnection so the same source runs on Android and the JVM.
 * The host app supplies the FCM token from FirebaseMessagingService.
 */
public final class EngageSdk {
    private String baseUrl = "http://localhost:8080";
    private String apiKey = "";
    private String customerId;
    private String platform = "ANDROID";
    private EngagePushMessage lastReceivedPush;

    public void initialize(String apiKey, String baseUrl) {
        this.apiKey = apiKey == null ? "" : apiKey;
        this.baseUrl = trimSlash(baseUrl == null ? "http://localhost:8080" : baseUrl);
    }

    public String identifiedCustomerId() {
        return customerId;
    }

    public EngagePushMessage lastReceivedPush() {
        return lastReceivedPush;
    }

    public String identify(EngageCustomer customer) throws IOException, EngageSdkException {
        StringBuilder body = new StringBuilder("{");
        boolean first = true;
        first = append(body, first, "customerId", customer.customerId != null ? customer.customerId : customerId);
        first = append(body, first, "externalId", customer.externalId);
        first = append(body, first, "anonymousId", customer.anonymousId);
        first = append(body, first, "email", customer.email);
        first = append(body, first, "phone", customer.phone);
        first = append(body, first, "firstName", customer.firstName);
        first = append(body, first, "lastName", customer.lastName);
        append(body, first, "language", customer.language);
        body.append("}");
        String response = request("POST", "/api/v1/sdk/identify", body.toString());
        String id = jsonField(response, "customerId");
        if (id == null || id.isBlank()) {
            throw new EngageSdkException(messageOf(response, "Identify did not return a customer"));
        }
        customerId = id;
        return id;
    }

    public void track(String eventName, Map<String, Object> properties) throws IOException, EngageSdkException {
        StringBuilder body = new StringBuilder("{");
        boolean first = true;
        first = append(body, first, "eventName", eventName);
        first = append(body, first, "platform", platform);
        first = append(body, first, "source", "MOBILE_SDK");
        first = append(body, first, "customerId", customerId);
        if (!first) {
            body.append(',');
        }
        body.append("\"properties\":").append(toJsonObject(properties == null ? Map.of() : properties));
        body.append("}");
        request("POST", "/api/v1/sdk/events", body.toString());
    }

    public void registerPushToken(String token) throws IOException, EngageSdkException {
        if (customerId == null) {
            throw new EngageSdkException("Identify a customer before registering a push token");
        }
        String body = "{\"customerId\":\"" + escape(customerId) + "\",\"pushToken\":\"" + escape(token)
                + "\",\"platform\":\"" + escape(platform) + "\"}";
        request("PUT", "/api/v1/sdk/push", body);
        track("Push Token Registered", Map.of("platform", platform));
    }

    public List<String> inbox() throws IOException, EngageSdkException {
        if (customerId == null) {
            throw new EngageSdkException("Identify a customer before reading the inbox");
        }
        String response = request("GET", "/api/v1/sdk/inbox?customerId=" + customerId, null);
        List<String> messages = new ArrayList<>();
        int index = 0;
        while (true) {
            int found = response.indexOf("\"messageId\"", index);
            if (found < 0) {
                break;
            }
            messages.add(jsonField(response.substring(found), "messageId"));
            index = found + 10;
        }
        return messages;
    }

    public EngagePushMessage receivePush(Map<String, String> data) throws IOException, EngageSdkException {
        String title = data == null ? "" : nullToEmpty(data.get("title"));
        String body = data == null ? "" : nullToEmpty(data.get("body"));
        if (body.isEmpty() && data != null) {
            body = nullToEmpty(data.get("message"));
        }
        EngagePushMessage message = new EngagePushMessage(title, body, data == null ? Map.of() : data);
        lastReceivedPush = message;
        track("Push Received", Map.of("title", title, "body", body, "platform", platform));
        return message;
    }

    public EngagePushMessage openPush(Map<String, String> data) throws IOException, EngageSdkException {
        EngagePushMessage message = receivePush(data);
        track("Push Opened", Map.of("title", message.title, "body", message.body, "platform", platform));
        return message;
    }

    private String request(String method, String path, String json) throws IOException, EngageSdkException {
        HttpURLConnection connection = (HttpURLConnection) new URL(baseUrl + path).openConnection();
        connection.setRequestMethod(method);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("X-Api-Key", apiKey);
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(15000);
        if (json != null) {
            connection.setDoOutput(true);
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(bytes);
            }
        }
        int status = connection.getResponseCode();
        InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
        String payload = read(stream);
        if (status < 200 || status >= 300) {
            throw new EngageSdkException(messageOf(payload, "Request failed with status " + status));
        }
        return payload;
    }

    private static String read(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        stream.transferTo(output);
        return output.toString(StandardCharsets.UTF_8);
    }

    private static boolean append(StringBuilder body, boolean first, String key, String value) {
        if (value == null || value.isBlank()) {
            return first;
        }
        if (!first) {
            body.append(',');
        }
        body.append('"').append(key).append("\":\"").append(escape(value)).append('"');
        return false;
    }

    private static String toJsonObject(Map<String, Object> properties) {
        StringBuilder json = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : properties.entrySet()) {
            if (!first) {
                json.append(',');
            }
            first = false;
            json.append('"').append(escape(entry.getKey())).append("\":");
            Object value = entry.getValue();
            if (value instanceof Number || value instanceof Boolean) {
                json.append(value);
            } else {
                json.append('"').append(escape(String.valueOf(value))).append('"');
            }
        }
        json.append('}');
        return json.toString();
    }

    static String jsonField(String json, String field) {
        String needle = "\"" + field + "\":\"";
        int start = json.indexOf(needle);
        if (start < 0) {
            return null;
        }
        start += needle.length();
        StringBuilder value = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char current = json.charAt(i);
            if (current == '\\' && i + 1 < json.length()) {
                value.append(json.charAt(++i));
                continue;
            }
            if (current == '"') {
                break;
            }
            value.append(current);
        }
        return value.toString();
    }

    private static String messageOf(String json, String fallback) {
        String message = jsonField(json, "message");
        return message == null || message.isBlank() ? fallback : message;
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String trimSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    public static final class EngageCustomer {
        public String customerId;
        public String externalId;
        public String anonymousId;
        public String email;
        public String phone;
        public String firstName;
        public String lastName;
        public String language;
    }

    public static final class EngagePushMessage {
        public final String title;
        public final String body;
        public final Map<String, String> payload;

        public EngagePushMessage(String title, String body, Map<String, String> payload) {
            this.title = title;
            this.body = body;
            this.payload = new LinkedHashMap<>(payload);
        }
    }
}
