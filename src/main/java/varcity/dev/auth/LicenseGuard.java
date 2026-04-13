package varcity.dev.auth;

import org.slf4j.Logger;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

public final class LicenseGuard {
    private static final String TOKEN_ENV = "VARCITY_SESSION_TOKEN";
    private static final long DEFAULT_GRACE_SECONDS = 0;

    private final Logger logger;
    private final Path tokenFile;
    private final Path cacheFile;
    private final LicenseApiClient apiClient;
    private final HwidProvider hwidProvider;
    private final long graceSeconds;

    public LicenseGuard(Logger logger, URI apiBaseUri) {
        this(logger, resolveTokenPath(), resolveCachePath(), new LicenseApiClient(HttpClient.newHttpClient(), apiBaseUri, Duration.ofSeconds(10)), new HwidProvider(), DEFAULT_GRACE_SECONDS);
    }

    LicenseGuard(Logger logger, Path tokenFile, Path cacheFile, LicenseApiClient apiClient, HwidProvider hwidProvider, long graceSeconds) {
        this.logger = logger;
        this.tokenFile = tokenFile;
        this.cacheFile = cacheFile;
        this.apiClient = apiClient;
        this.hwidProvider = hwidProvider;
        this.graceSeconds = graceSeconds;
    }

    public GuardResult enforce() {
        try {
            String sessionToken = loadSessionToken().orElseThrow(() -> new IllegalStateException("SESSION_TOKEN_MISSING"));
            String hwid = hwidProvider.computeHwid();
            String deviceMeta = System.getProperty("os.name", "") + "|" + System.getProperty("os.arch", "");
            LicenseApiClient.ValidateResponse response = apiClient.validateOrBind(sessionToken, hwid, deviceMeta);
            if (response.allowed()) {
                writeLastSuccessEpoch(Instant.now().getEpochSecond());
                return GuardResult.allowed(response.boundNow() ? "BOUND_NOW" : "ALREADY_BOUND", response.message());
            }
            logger.warn("License denied: {} {}", response.errorCode(), response.message());
            return GuardResult.denied(response.errorCode(), response.message());
        } catch (Exception e) {
            if (withinGracePeriod()) {
                logger.warn("License backend unreachable, allowing under grace period: {}", e.getMessage());
                return GuardResult.allowed("GRACE_PERIOD", "Allowed by grace period");
            }
            logger.error("License validation failed closed", e);
            return GuardResult.denied("VALIDATION_UNREACHABLE", e.getMessage());
        }
    }

    private Optional<String> loadSessionToken() throws IOException {
        String fromEnv = System.getenv(TOKEN_ENV);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return Optional.of(fromEnv.trim());
        }
        if (Files.exists(tokenFile)) {
            String token = Files.readString(tokenFile, StandardCharsets.UTF_8).trim();
            if (!token.isBlank()) {
                return Optional.of(token);
            }
        }
        return Optional.empty();
    }

    private boolean withinGracePeriod() {
        if (graceSeconds <= 0) {
            return false;
        }
        try {
            if (!Files.exists(cacheFile)) {
                return false;
            }
            long lastGood = Long.parseLong(Files.readString(cacheFile, StandardCharsets.UTF_8).trim());
            return Instant.now().getEpochSecond() - lastGood <= graceSeconds;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void writeLastSuccessEpoch(long epochSeconds) {
        try {
            Files.createDirectories(cacheFile.getParent());
            Files.writeString(cacheFile, Long.toString(epochSeconds), StandardCharsets.UTF_8);
        } catch (Exception e) {
            logger.warn("Unable to write license cache: {}", e.getMessage());
        }
    }

    private static Path resolveTokenPath() {
        return resolveAuthDir().resolve("session.token");
    }

    private static Path resolveCachePath() {
        return resolveAuthDir().resolve("last-success.txt");
    }

    private static Path resolveAuthDir() {
        String appData = System.getenv("APPDATA");
        if (appData == null || appData.isBlank()) {
            appData = System.getProperty("user.home");
        }
        return Path.of(appData, "varcity", "auth");
    }

    public record GuardResult(boolean allowed, String code, String message) {
        static GuardResult allowed(String code, String message) {
            return new GuardResult(true, code, message);
        }

        static GuardResult denied(String code, String message) {
            return new GuardResult(false, code, message);
        }
    }
}
