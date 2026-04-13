package varcity.dev.enforcement;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public final class SessionTokenProvider {
    private SessionTokenProvider() {}

    public static Optional<String> load() {
        String fromEnv = System.getenv("VARCITY_SESSION_TOKEN");
        if (fromEnv != null && !fromEnv.isBlank()) {
            return Optional.of(fromEnv.trim());
        }
        try {
            String appData = System.getenv("APPDATA");
            if (appData == null || appData.isBlank()) {
                appData = System.getProperty("user.home");
            }
            Path tokenFile = Path.of(appData, "varcity", "auth", "session.token");
            if (Files.exists(tokenFile)) {
                String token = Files.readString(tokenFile, StandardCharsets.UTF_8).trim();
                if (!token.isBlank()) {
                    return Optional.of(token);
                }
            }
        } catch (Exception ignored) {
        }
        return Optional.empty();
    }
}
