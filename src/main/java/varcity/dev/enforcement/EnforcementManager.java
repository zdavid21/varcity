package varcity.dev.enforcement;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import varcity.dev.enforcement.EnforcementDtos.AuthStatusResponse;

public final class EnforcementManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("VarcityEnforcement");

    private static volatile EnforcementState state = EnforcementState.UNAVAILABLE;
    private static volatile String referenceId = "";
    private static volatile String reason = "";
    private static volatile String enforcementId = "";
    private static volatile boolean retrySuggested;

    private final EnforcementApiClient apiClient;

    public EnforcementManager(EnforcementApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public EnforcementState refresh() {
        String token = SessionTokenProvider.load().orElse("");
        if (token.isBlank()) {
            state = EnforcementState.UNAVAILABLE;
            retrySuggested = true;
            return state;
        }
        HttpJsonClient.ApiResult<AuthStatusResponse> result = apiClient.authStatus(token);
        if (!result.success() || result.body() == null) {
            state = EnforcementState.UNAVAILABLE;
            retrySuggested = true;
            LOGGER.warn("Enforcement status unavailable: {}", result.errorCode());
            return state;
        }

        AuthStatusResponse body = result.body();
        state = EnforcementState.fromBackend(body.enforcementState());
        referenceId = body.referenceId() == null ? "" : body.referenceId();
        reason = body.reason() == null ? "" : body.reason();
        enforcementId = body.enforcementId() == null ? "" : body.enforcementId();
        retrySuggested = false;
        LOGGER.info("Enforcement state loaded: {}", state);
        return state;
    }

    public HttpJsonClient.ApiResult<EnforcementDtos.AppealResponse> submitAppeal(String message) {
        String token = SessionTokenProvider.load().orElse("");
        if (token.isBlank()) {
            return HttpJsonClient.ApiResult.error("AUTH_REQUIRED", "Not authenticated");
        }
        if (enforcementId.isBlank()) {
            return HttpJsonClient.ApiResult.error("NO_ENFORCEMENT_ID", "No enforcement reference");
        }
        return apiClient.submitAppeal(token, enforcementId, message);
    }

    public HttpJsonClient.ApiResult<EnforcementDtos.SignalResponse> sendRiskSignal(String userId, String signalType, String signalValue, String metadata) {
        String token = SessionTokenProvider.load().orElse("");
        if (token.isBlank()) {
            return HttpJsonClient.ApiResult.error("AUTH_REQUIRED", "Not authenticated");
        }
        return apiClient.sendRiskSignal(token, userId, signalType, signalValue, metadata);
    }

    public static EnforcementState state() { return state; }
    public static boolean restricted() { return state.isRestricted(); }
    public static boolean retrySuggested() { return retrySuggested; }
    public static String referenceId() { return referenceId; }
    public static String reason() { return reason; }
}
