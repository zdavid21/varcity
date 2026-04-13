package varcity.dev.auth;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

public final class LicenseApiClient {
    private static final Gson GSON = new GsonBuilder().create();
    private static final String VALIDATE_PATH = "/api/license/validate-or-bind";

    private final HttpClient httpClient;
    private final URI apiBaseUri;
    private final Duration timeout;

    public LicenseApiClient(HttpClient httpClient, URI apiBaseUri, Duration timeout) {
        if (!"https".equalsIgnoreCase(apiBaseUri.getScheme())) {
            throw new IllegalArgumentException("API URL must use HTTPS");
        }
        this.httpClient = httpClient;
        this.apiBaseUri = apiBaseUri;
        this.timeout = timeout;
    }

    public ValidateResponse validateOrBind(String sessionToken, String hwid, String deviceMeta) throws Exception {
        ValidateRequest payload = new ValidateRequest(hwid, deviceMeta, Instant.now().getEpochSecond(), UUID.randomUUID().toString());
        String body = GSON.toJson(payload);
        long timestamp = Instant.now().getEpochSecond();
        String nonce = UUID.randomUUID().toString();
        String signature = sign(sessionToken, "POST", VALIDATE_PATH, timestamp, nonce, body);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(apiBaseUri.resolve(VALIDATE_PATH))
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + sessionToken)
                .header("X-Timestamp", String.valueOf(timestamp))
                .header("X-Nonce", nonce)
                .header("X-Signature", signature)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.body() == null || response.body().isBlank()) {
            return new ValidateResponse(false, "EMPTY_RESPONSE", "License server returned empty response", false, 0);
        }
        ValidateResponse parsed = GSON.fromJson(response.body(), ValidateResponse.class);
        if (parsed == null) {
            return new ValidateResponse(false, "PARSE_ERROR", "Failed to parse server response", false, 0);
        }
        return parsed;
    }

    private static String sign(String secret, String method, String path, long timestamp, String nonce, String body) throws Exception {
        String contentHash = sha256Hex(body);
        String canonical = method + "\n" + path + "\n" + timestamp + "\n" + nonce + "\n" + contentHash;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hmac = mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(hmac);
    }

    private static String sha256Hex(String input) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] out = digest.digest(input.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder(out.length * 2);
        for (byte b : out) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    public record ValidateRequest(String hwid, String deviceMeta, long clientTs, String clientNonce) {}

    public record ValidateResponse(
            boolean allowed,
            String errorCode,
            String message,
            boolean boundNow,
            long serverTs
    ) {}
}
