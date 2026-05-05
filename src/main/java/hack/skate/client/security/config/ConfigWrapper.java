package hack.skate.client.security.config;

import com.google.gson.JsonObject;

public final class ConfigWrapper {
    private final String user;
    private final String name;
    private final String description;
    private final String id;
    private final String token;
    private final JsonObject config;

    public ConfigWrapper(String user, String name, String description, String id, String token, JsonObject config) {
        this.user = user;
        this.name = name;
        this.description = description;
        this.id = id;
        this.token = token;
        this.config = config;
    }

    public String getUser() {
        return user;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getId() {
        return id;
    }

    public String getToken() {
        return token;
    }

    public JsonObject getConfig() {
        return config;
    }
}

