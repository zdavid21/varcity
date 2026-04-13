package varcity.dev.enforcement;

import org.junit.jupiter.api.Test;
import varcity.dev.enforcement.EnforcementDtos.AppealResponse;
import varcity.dev.enforcement.EnforcementDtos.AuthStatusResponse;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class HttpJsonClientTest {
    @Test
    void restrictedResponseHandled() {
        HttpJsonClient client = new HttpJsonClient((uri, headers, body, timeoutMs) ->
                new HttpJsonClient.HttpResult(200, "{\"ok\":true,\"enforcementState\":\"permanent_ban\",\"referenceId\":\"REF-1\",\"reason\":\"Abuse\",\"enforcementId\":\"E-1\"}"), 1000, 0);
        var result = client.postJson(URI.create("https://example/api"), Map.of(), Map.of("x", "y"), AuthStatusResponse.class);
        assertTrue(result.success());
        assertEquals("permanent_ban", result.body().enforcementState());
    }

    @Test
    void malformedJsonSafeFailure() {
        HttpJsonClient client = new HttpJsonClient((uri, headers, body, timeoutMs) ->
                new HttpJsonClient.HttpResult(200, "{not-json"), 1000, 0);
        var result = client.postJson(URI.create("https://example/api"), Map.of(), Map.of("x", "y"), AuthStatusResponse.class);
        assertFalse(result.success());
        assertEquals("MALFORMED_JSON", result.errorCode());
    }

    @Test
    void timeoutRetryBehavior() {
        AtomicInteger attempts = new AtomicInteger();
        HttpJsonClient client = new HttpJsonClient((uri, headers, body, timeoutMs) -> {
            int now = attempts.incrementAndGet();
            if (now < 3) {
                throw new RuntimeException("timeout");
            }
            return new HttpJsonClient.HttpResult(200, "{\"ok\":true,\"enforcementState\":\"warning\"}");
        }, 200, 2);
        var result = client.postJson(URI.create("https://example/api"), Map.of(), Map.of("x", "y"), AuthStatusResponse.class);
        assertTrue(result.success());
        assertEquals(3, attempts.get());
    }

    @Test
    void appealSubmissionPayload() {
        AtomicReference<String> capturedBody = new AtomicReference<>();
        HttpJsonClient client = new HttpJsonClient((uri, headers, body, timeoutMs) -> {
            capturedBody.set(body);
            return new HttpJsonClient.HttpResult(200, "{\"ok\":true,\"message\":\"submitted\"}");
        }, 1000, 0);
        EnforcementApiClient apiClient = new EnforcementApiClient(
                new EnforcementConfig("https://example", "k", 1000, 0),
                client
        );
        var result = apiClient.submitAppeal("session", "ENF-5", "Please review");
        assertTrue(result.success());
        assertTrue(capturedBody.get().contains("\"enforcement_id\":\"ENF-5\""));
        assertTrue(capturedBody.get().contains("\"message\":\"Please review\""));
    }

    @Test
    void nonRestrictedHappyPath() {
        HttpJsonClient client = new HttpJsonClient((uri, headers, body, timeoutMs) ->
                new HttpJsonClient.HttpResult(200, "{\"ok\":true,\"enforcementState\":\"warning\"}"), 1000, 0);
        var result = client.postJson(URI.create("https://example/api"), Map.of(), Map.of("x", "y"), AuthStatusResponse.class);
        assertTrue(result.success());
        assertEquals("warning", result.body().enforcementState());
    }
}
