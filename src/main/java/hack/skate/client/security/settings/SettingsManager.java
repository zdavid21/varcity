package hack.skate.client.security.settings;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import hack.skate.client.core.ClientProfile;

public final class SettingsManager {
    private SettingsManager() {}

    public static void loadsettings(String rawJson) {
        try {
            JsonObject obj = JsonParser.parseString(rawJson).getAsJsonObject();
            ClientProfile.settings.put("settings", obj);
        } catch (Exception ignored) {
        }
    }
}

