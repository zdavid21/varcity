package hack.skate.client.core;

public final class TokenStore {
    private static TokenStore instance;

    private final String username;
    private final String userId;
    private final String hwid;
    private final String sessionId;

    private TokenStore(String username, String userId, String hwid, String sessionId) {
        this.username = username;
        this.userId = userId;
        this.hwid = hwid;
        this.sessionId = sessionId;
    }

    public static void createInstance(String username, String userId, String hwid, String sessionId) {
        instance = new TokenStore(username, userId, hwid, sessionId);
    }

    public static TokenStore getInstance() {
        return instance;
    }

    public String getSessionID() {
        return sessionId;
    }

    public String getUsername() {
        return username;
    }

    public String getUserId() {
        return userId;
    }

    public String getHwid() {
        return hwid;
    }
}

