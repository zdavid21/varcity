package varcity.dev.enforcement;

import varcity.dev.enforcement.EnforcementDtos.AppealRequest;
import varcity.dev.enforcement.EnforcementDtos.AppealResponse;
import varcity.dev.enforcement.EnforcementDtos.AuthStatusRequest;
import varcity.dev.enforcement.EnforcementDtos.AuthStatusResponse;
import varcity.dev.enforcement.EnforcementDtos.SignalRequest;
import varcity.dev.enforcement.EnforcementDtos.SignalResponse;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

public final class EnforcementApiClient {
    private final EnforcementConfig config;
    private final HttpJsonClient http;

    public EnforcementApiClient(EnforcementConfig config) {
        this(config, HttpJsonClient.withDefaultTransport(config.requestTimeoutMs(), config.retryCount()));
    }

    EnforcementApiClient(EnforcementConfig config, HttpJsonClient http) {
        this.config = config;
        this.http = http;
    }

    public HttpJsonClient.ApiResult<AuthStatusResponse> authStatus(String sessionToken) {
        URI uri = URI.create(config.baseApiUrl() + "/api/auth/status.php");
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("Authorization", "Bearer " + sessionToken);
        return http.postJson(uri, headers, new AuthStatusRequest(sessionToken), AuthStatusResponse.class);
    }

    public HttpJsonClient.ApiResult<AppealResponse> submitAppeal(String sessionToken, String enforcementId, String message) {
        URI uri = URI.create(config.baseApiUrl() + "/api/appeals.php");
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("Authorization", "Bearer " + sessionToken);
        return http.postJson(uri, headers, new AppealRequest(enforcementId, message), AppealResponse.class);
    }

    public HttpJsonClient.ApiResult<SignalResponse> sendRiskSignal(String sessionToken, String userId, String signalType, String signalValue, String metadata) {
        URI uri = URI.create(config.baseApiUrl() + "/api/signals.php");
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("Authorization", "Bearer " + sessionToken);
        SignalRequest payload = new SignalRequest(config.signalsApiKey(), userId, signalType, signalValue, metadata);
        return http.postJson(uri, headers, payload, SignalResponse.class);
    }
}
