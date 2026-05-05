package hack.skate.client.security.theme;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import hack.skate.client.core.ClientProfile;

public final class Theme {
    private Theme() {}

    public static void loadTheme(String rawJson) {
        try {
            JsonObject obj = JsonParser.parseString(rawJson).getAsJsonObject();
            ClientProfile.settings.put("theme", obj);
        } catch (Exception ignored) {
        }
    }
}

