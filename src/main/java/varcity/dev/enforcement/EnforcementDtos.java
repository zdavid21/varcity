package varcity.dev.enforcement;

public final class EnforcementDtos {
    private EnforcementDtos() {}

    public record AuthStatusRequest(String sessionToken) {}

    public record AuthStatusResponse(
            boolean ok,
            String enforcementState,
            String referenceId,
            String reason,
            String enforcementId
    ) {}

    public record AppealRequest(String enforcement_id, String message) {}

    public record AppealResponse(boolean ok, String errorCode, String message) {}

    public record SignalRequest(
            String api_key,
            String user_id,
            String signal_type,
            String signal_value,
            String metadata
    ) {}

    public record SignalResponse(boolean ok, String errorCode, String message) {}
}
