package hack.skate.client.security.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

public final class JsonUtils {
    public static final Gson gson = new GsonBuilder().disableHtmlEscaping().create();

    private JsonUtils() {}
}

