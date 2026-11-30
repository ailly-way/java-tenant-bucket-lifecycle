package com.example.game;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class InfraiClient {
    public static final String BASE_URL = "https://api.infrai.cc";
    private final HttpClient http;
    private final String key;

    public InfraiClient(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("INFRAI_API_KEY is required");
        }
        this.key = key;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public ApiResult call(String method, String path, String body) throws IOException, InterruptedException {
        int attempts = 0;
        while (true) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(BASE_URL + path))
                    .timeout(Duration.ofSeconds(30))
                    .header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json");
            if (body == null) {
                builder.method(method, HttpRequest.BodyPublishers.noBody());
            } else {
                builder.method(method, HttpRequest.BodyPublishers.ofString(body));
            }
            HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            ApiResult result = ApiResult.decode(response.statusCode(), response.body());
            if (response.statusCode() == 429 && attempts < 3) {
                long delay = 200L * (1L << attempts++);
                Thread.sleep(delay);
                continue;
            }
            if (!result.ok()) {
                throw new InfraiException(result.errorCode(), result.body(), response.statusCode());
            }
            return result;
        }
    }

    public ApiResult createBucket(String name, String idempotencyKey) throws IOException, InterruptedException {
        // Canonical capability: storage.bucket.create. The request schema uses name.
        return call("POST", "/v1/storage/bucket/create", "{\"name\":\"" + json(name) + "\"}");
    }

    public ApiResult createKey(String name, String idempotencyKey) throws IOException, InterruptedException {
        return call("POST", "/v1/account/keys/create", "{\"name\":\"" + json(name) + "\",\"idempotency_key\":\"" + json(idempotencyKey) + "\"}");
    }

    public ApiResult deleteBucket(String bucket) throws IOException, InterruptedException {
        return call("DELETE", "/v1/storage/bucket/delete/" + segment(bucket), null);
    }

    public ApiResult revokeKey(String id) throws IOException, InterruptedException {
        return call("DELETE", "/v1/account/keys/revoke/" + segment(id), null);
    }

    private static String segment(String value) { return value.replace("/", "%2F"); }
    private static String json(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }

    public record ApiResult(boolean ok, String body, String errorCode) {
        static ApiResult decode(int status, String body) {
            boolean ok = body.contains("\"ok\":true") || body.contains("\"ok\": true");
            String code = extract(body, "code");
            return new ApiResult(ok, body, code == null ? "UNKNOWN_ERROR" : code);
        }
        static String extract(String body, String field) {
            String marker = "\"" + field + "\"";
            int start = body.indexOf(marker);
            if (start < 0) return null;
            int colon = body.indexOf(':', start);
            int first = body.indexOf('"', colon + 1);
            int last = body.indexOf('"', first + 1);
            return first >= 0 && last > first ? body.substring(first + 1, last) : null;
        }
        public String value(String field) { return extract(body, field); }
    }

    public static final class InfraiException extends IOException {
        public InfraiException(String code, String body, int status) { super(code + " (HTTP " + status + "): " + body); }
    }
}
