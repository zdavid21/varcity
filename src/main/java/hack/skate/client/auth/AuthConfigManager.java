package hack.skate.client.auth;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class AuthConfigManager {
    private static final Gson GSON = new Gson();
    private static final Path CONFIG_PATH = Paths.get("config", "skate-auth.json");

    private AuthConfigManager() {
    }

    public static CachedSession load() {
        try {
            if (!Files.exists(CONFIG_PATH)) {
                return null;
            }
            String raw = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(raw).getAsJsonObject();

            String license = root.has("license") ? root.get("license").getAsString() : "";
            String sessionToken = root.has("sessionToken") ? root.get("sessionToken").getAsString() : "";
            long expiresAt = root.has("expiresAt") ? root.get("expiresAt").getAsLong() : 0L;
            String hwid = root.has("hwid") ? root.get("hwid").getAsString() : "";

            if (sessionToken.isEmpty()) {
                return null;
            }
            return new CachedSession(license, sessionToken, expiresAt, hwid);
        } catch (Exception ignored) {
            return null;
        }
    }

    public static void save(CachedSession data) {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            JsonObject root = new JsonObject();
            root.addProperty("license", data.license());
            root.addProperty("sessionToken", data.sessionToken());
            root.addProperty("expiresAt", data.expiresAtEpochSec());
            root.addProperty("hwid", data.hwid());
            Files.writeString(CONFIG_PATH, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    public static void clear() {
        try {
            Files.deleteIfExists(CONFIG_PATH);
        } catch (Exception ignored) {
        }
    }

    public record CachedSession(String license, String sessionToken, long expiresAtEpochSec, String hwid) {
    }
}
