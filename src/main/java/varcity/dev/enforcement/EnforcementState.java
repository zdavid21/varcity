package varcity.dev.enforcement;

public enum EnforcementState {
    ALLOWED,
    WARNING,
    TEMP_SUSPENSION,
    PERMANENT_BAN,
    UNAVAILABLE;

    public static EnforcementState fromBackend(String raw) {
        if (raw == null) {
            return ALLOWED;
        }
        return switch (raw.toLowerCase()) {
            case "warning" -> WARNING;
            case "temp_suspension" -> TEMP_SUSPENSION;
            case "permanent_ban" -> PERMANENT_BAN;
            default -> ALLOWED;
        };
    }

    public boolean isRestricted() {
        return this == TEMP_SUSPENSION || this == PERMANENT_BAN;
    }
}
