package hack.skate.client.core;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import hack.skate.client.security.config.ConfigWrapper;

public class ClientProfile {
    public static final UserConstant USERID = new UserConstant("Id", "");
    public static final UserConstant USERNAME = new UserConstant("Username", "");
    public static final UserConstant PLAN = new UserConstant("Plan", "");
    public static final UserConstant GUIKEY = new UserConstant("Key", 0);
    public static final Map<String, List<String>> ircMessages = new HashMap<String, List<String>>();
    public static final Map<String, ConfigWrapper> configs = new ConcurrentHashMap<String, ConfigWrapper>();
    public static final Map<String, JsonObject> settings = new ConcurrentHashMap<String, JsonObject>();
    public static final List<JsonObject> themes = new ArrayList<JsonObject>();
    public static final UserConstant searchBar = new UserConstant("Search Bar", true);
    public static final UserConstant glow = new UserConstant("Glow", true);

    public static class UserConstant {
        private final String key;
        private Object value;

        public UserConstant(String key, Object value) {
            this.key = key;
            this.value = value;
        }

        public String getKey() {
            return this.key;
        }

        public Object getValue() {
            return this.value;
        }

        public void setValue(Object value) {
            this.value = value;
        }
    }
}
