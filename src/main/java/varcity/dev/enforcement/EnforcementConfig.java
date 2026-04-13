package varcity.dev.enforcement;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public record EnforcementConfig(
        String baseApiUrl,
        String signalsApiKey,
        int requestTimeoutMs,
        int retryCount
) {
    public static EnforcementConfig load() {
        Path path = resolveConfigPath();
        Properties p = new Properties();
        if (Files.exists(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                p.load(in);
            } catch (IOException ignored) {
            }
        }
        String baseApiUrl = p.getProperty("baseApiUrl");
        if (baseApiUrl == null || baseApiUrl.isBlank()) {
            baseApiUrl = System.getenv("VARCITY_API_BASE_URL");
        }
        if (baseApiUrl == null || baseApiUrl.isBlank()) {
            baseApiUrl = "https://varcity.lol/";
        }

        return new EnforcementConfig(
                baseApiUrl,
                p.getProperty("signalsApiKey", ""),
                Integer.parseInt(p.getProperty("requestTimeoutMs", "8000")),
                Integer.parseInt(p.getProperty("retryCount", "1"))
        );
    }

    private static Path resolveConfigPath() {
        String appData = System.getenv("APPDATA");
        if (appData == null || appData.isBlank()) {
            appData = System.getProperty("user.home");
        }
        return Path.of(appData, "varcity", "enforcement.properties");
    }
}
