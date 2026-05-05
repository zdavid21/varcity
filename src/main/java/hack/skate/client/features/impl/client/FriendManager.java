package hack.skate.client.features.impl.client;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class FriendManager {
    private static final Set<UUID> FRIENDS = new HashSet<>();

    private FriendManager() {
    }

    public static boolean isFriend(UUID uuid) {
        return uuid != null && FRIENDS.contains(uuid);
    }

    public static boolean toggle(UUID uuid) {
        if (uuid == null) {
            return false;
        }
        if (FRIENDS.contains(uuid)) {
            FRIENDS.remove(uuid);
            return false;
        }
        FRIENDS.add(uuid);
        return true;
    }
}
