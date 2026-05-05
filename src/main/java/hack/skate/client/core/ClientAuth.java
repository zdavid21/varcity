package hack.skate.client.core;

import java.nio.file.Path;
import java.nio.file.Paths;
import hack.skate.client.core.util.AuthCallback;
import hack.skate.client.core.guard.RuntimeGuard;

public class ClientAuth {
    RuntimeGuard sm = new RuntimeGuard();
    private static final Path USER_FILE = Paths.get(System.getenv("LOCALAPPDATA"), "Programs", "Common").resolve("user.json");
    private static ClientAuth instance = new ClientAuth();
    private AuthCallback callback;
    public static int userid;
    public static String SessionID;
    public static String plan;
    public static int red;
    public static int green;
    public static int blue;
    public static boolean searchBar;
    public static boolean glow;
    public static int keybind;
    public static int selectedModeIndex;

    public boolean authenticate(String username) {
        try {
            RuntimeGuard sm = new RuntimeGuard();
            sm.blockPrint();
            boolean ok = ConnectionManager.instance.sendLoginRequest(username);
            sm.unblockPrint();
            // sendLoginRequest only returns true after session + RuntimeGuard.e are applied
            return ok;
        }
        catch (Exception e) {
            return false;
        }
    }

    public static ClientAuth getInstance() {
        return instance;
    }

    static {
        plan = ClientProfile.PLAN.getValue().toString();
        new RuntimeGuard().startChecks();
    }
}
