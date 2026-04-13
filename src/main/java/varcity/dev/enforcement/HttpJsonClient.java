package varcity.dev.enforcement;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

public final class HttpJsonClient {
    private static final Gson GSON = new Gson();

    public interface Transport {
        HttpResult postJson(URI uri, Map<String, String> headers, String body, int timeoutMs) throws Exception;
    }

    public record HttpResult(int status, String body) {}

    private final Transport transport;
    private final int timeoutMs;
    private final int retries;

    public HttpJsonClient(Transport transport, int timeoutMs, int retries) {
        this.transport = transport;
        this.timeoutMs = timeoutMs;
        this.retries = retries;
    }

    public static HttpJsonClient withDefaultTransport(int timeoutMs, int retries) {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(timeoutMs)).build();
        Transport transport = (uri, headers, body, requestTimeoutMs) -> {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(uri)
                    .timeout(Duration.ofMillis(requestTimeoutMs))
                    .POST(HttpRequest.BodyPublishers.ofString(body));
            headers.forEach(builder::header);
            HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            return new HttpResult(response.statusCode(), response.body());
        };
        return new HttpJsonClient(transport, timeoutMs, retries);
    }

    public <T> ApiResult<T> postJson(URI uri, Map<String, String> headers, Object request, Class<T> responseType) {
        String body = GSON.toJson(request);
        Exception last = null;
        for (int attempt = 0; attempt <= retries; attempt++) {
            try {
                HttpResult result = transport.postJson(uri, headers, body, timeoutMs);
                if (result.body() == null || result.body().isBlank()) {
                    return ApiResult.error("EMPTY_RESPONSE", "Server returned empty response");
                }
                T parsed = GSON.fromJson(result.body(), responseType);
                if (parsed == null) {
                    return ApiResult.error("MALFORMED_JSON", "Malformed response");
                }
                return ApiResult.ok(result.status(), parsed);
            } catch (JsonSyntaxException jsonSyntaxException) {
                return ApiResult.error("MALFORMED_JSON", "Malformed response");
            } catch (Exception e) {
                last = e;
            }
        }
        return ApiResult.error("NETWORK_ERROR", last == null ? "Network request failed" : last.getMessage());
    }

    public record ApiResult<T>(boolean success, int status, T body, String errorCode, String errorMessage) {
        static <T> ApiResult<T> ok(int status, T body) {
            return new ApiResult<>(true, status, body, null, null);
        }

        static <T> ApiResult<T> error(String errorCode, String errorMessage) {
            return new ApiResult<>(false, 0, null, errorCode, errorMessage);
        }
    }
}
