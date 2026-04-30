package hack.skate.client.auth;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

public final class AuthManager {
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    private static final String BASE_URL = "https://yourdomain.com/api";
    private static final String LOGIN_URL = BASE_URL + "/auth-login.php";
    private static final String VERIFY_URL = BASE_URL + "/auth-verify.php";
    private static final long VERIFY_INTERVAL_SEC = 120L;

    private static Session session = Session.empty();

    private AuthManager() {
    }

    public static Session getSession() {
        return session;
    }

    public static boolean canUsePremium() {
        if (session.state != AuthState.AUTHENTICATED
                || session.sessionToken.isEmpty()
                || nowEpochSec() >= session.expiresAtEpochSec) {
            return false;
        }

        long now = nowEpochSec();
        if (now - session.lastVerifiedAtEpochSec > VERIFY_INTERVAL_SEC) {
            return verifySession() == AuthState.AUTHENTICATED;
        }

        return true;
    }

    public static AuthState restoreAndVerify() {
        AuthConfigManager.CachedSession cached = AuthConfigManager.load();
        if (cached == null) {
            session = Session.withState(AuthState.UNAUTHENTICATED, "No saved session");
            return session.state;
        }

        String currentHwid = Fingerprint.create();
        if (!cached.hwid().isEmpty() && !cached.hwid().equals(currentHwid)) {
            logout();
            session = Session.withState(AuthState.UNAUTHENTICATED, "Device changed");
            return session.state;
        }

        session = new Session(
                AuthState.UNAUTHENTICATED,
                cached.license(),
                cached.sessionToken(),
                cached.expiresAtEpochSec(),
                currentHwid,
                "Restored cached session",
                0L
        );
        return verifySession();
    }

    public static AuthState login(String license) {
        try {
            String hwid = Fingerprint.create();
            String nonce = UUID.randomUUID().toString();
            long issuedAt = nowEpochSec();

            JsonObject payload = new JsonObject();
            payload.addProperty("license", license);
            payload.addProperty("hwid", hwid);
            payload.addProperty("nonce", nonce);
            payload.addProperty("issuedAt", issuedAt);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(LOGIN_URL))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                session = Session.withState(AuthState.SERVER_ERROR, "Server returned " + response.statusCode());
                return session.state;
            }

            JsonObject body = JsonParser.parseString(response.body()).getAsJsonObject();
            boolean ok = body.has("success") && body.get("success").getAsBoolean();
            if (!ok) {
                String message = body.has("message") ? body.get("message").getAsString() : "Login failed";
                session = Session.withState(AuthState.UNAUTHENTICATED, message);
                return session.state;
            }

            String sessionToken = body.has("sessionToken") ? body.get("sessionToken").getAsString() : "";
            long expiresAt = body.has("expiresAt") ? body.get("expiresAt").getAsLong() : 0L;
            String message = body.has("message") ? body.get("message").getAsString() : "Success";
            String signature = body.has("sig") ? body.get("sig").getAsString() : "";

            String canonical = "type=login"
                    + "&license=" + license
                    + "&hwid=" + hwid
                    + "&nonce=" + nonce
                    + "&sessionToken=" + sessionToken
                    + "&expiresAt=" + expiresAt;

            if (!ResponseSignatureVerifier.verify(canonical, signature)) {
                session = Session.withState(AuthState.SERVER_ERROR, "Invalid server signature");
                return session.state;
            }

            session = new Session(AuthState.AUTHENTICATED, license, sessionToken, expiresAt, hwid, message, nowEpochSec());
            AuthConfigManager.save(new AuthConfigManager.CachedSession(license, sessionToken, expiresAt, hwid));
            return session.state;
        } catch (Exception ignored) {
            session = Session.withState(AuthState.NETWORK_ERROR, "Connection failed");
            return session.state;
        }
    }

    public static AuthState verifySession() {
        if (session.sessionToken.isEmpty()) {
            session = Session.withState(AuthState.UNAUTHENTICATED, "Missing session token");
            return session.state;
        }
        if (nowEpochSec() >= session.expiresAtEpochSec) {
            logout();
            session = Session.withState(AuthState.EXPIRED, "Session expired");
            return session.state;
        }

        try {
            String nonce = UUID.randomUUID().toString();
            long issuedAt = nowEpochSec();

            JsonObject payload = new JsonObject();
            payload.addProperty("sessionToken", session.sessionToken);
            payload.addProperty("hwid", session.hwid);
            payload.addProperty("nonce", nonce);
            payload.addProperty("issuedAt", issuedAt);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(VERIFY_URL))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload.toString(), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                session = new Session(AuthState.SERVER_ERROR, session.license, "", 0L, session.hwid, "Session verify failed", 0L);
                AuthConfigManager.clear();
                return session.state;
            }

            JsonObject body = JsonParser.parseString(response.body()).getAsJsonObject();
            boolean ok = body.has("valid") && body.get("valid").getAsBoolean();
            if (!ok) {
                String message = body.has("message") ? body.get("message").getAsString() : "Session invalid";
                session = new Session(AuthState.UNAUTHENTICATED, session.license, "", 0L, session.hwid, message, 0L);
                AuthConfigManager.clear();
                return session.state;
            }

            long updatedExpiry = body.has("expiresAt") ? body.get("expiresAt").getAsLong() : session.expiresAtEpochSec;
            String signature = body.has("sig") ? body.get("sig").getAsString() : "";
            String canonical = "type=verify"
                    + "&sessionToken=" + session.sessionToken
                    + "&hwid=" + session.hwid
                    + "&nonce=" + nonce
                    + "&expiresAt=" + updatedExpiry;
            if (!ResponseSignatureVerifier.verify(canonical, signature)) {
                session = new Session(AuthState.SERVER_ERROR, session.license, "", 0L, session.hwid, "Invalid server signature", 0L);
                AuthConfigManager.clear();
                return session.state;
            }

            session = new Session(AuthState.AUTHENTICATED, session.license, session.sessionToken, updatedExpiry, session.hwid, "Session verified", nowEpochSec());
            AuthConfigManager.save(new AuthConfigManager.CachedSession(session.license, session.sessionToken, updatedExpiry, session.hwid));
            return session.state;
        } catch (Exception ignored) {
            session = new Session(AuthState.NETWORK_ERROR, session.license, session.sessionToken, session.expiresAtEpochSec, session.hwid, "Verify connection failed", session.lastVerifiedAtEpochSec);
            return session.state;
        }
    }

    public static void logout() {
        session = Session.empty();
        AuthConfigManager.clear();
    }

    private static long nowEpochSec() {
        return System.currentTimeMillis() / 1000L;
    }

    public static final class Session {
        public final AuthState state;
        public final String license;
        public final String sessionToken;
        public final long expiresAtEpochSec;
        public final String hwid;
        public final String message;
        public final long lastVerifiedAtEpochSec;

        private Session(AuthState state, String license, String sessionToken, long expiresAtEpochSec, String hwid, String message, long lastVerifiedAtEpochSec) {
            this.state = state;
            this.license = license;
            this.sessionToken = sessionToken;
            this.expiresAtEpochSec = expiresAtEpochSec;
            this.hwid = hwid;
            this.message = message;
            this.lastVerifiedAtEpochSec = lastVerifiedAtEpochSec;
        }

        private static Session empty() {
            return new Session(AuthState.UNAUTHENTICATED, "", "", 0L, "", "Not authenticated", 0L);
        }

        private static Session withState(AuthState state, String message) {
            return new Session(state, "", "", 0L, Fingerprint.create(), message, 0L);
        }
    }
}
