package varcity.dev.managers;

import net.minecraft.entity.player.PlayerEntity;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class FriendManager {
    private final Set<UUID> friends = new HashSet<>();

    public boolean isFriend(PlayerEntity player) {
        if (player == null) return false;
        return friends.contains(player.getUuid());
    }

    public void add(PlayerEntity player) {
        if (player == null) return;
        friends.add(player.getUuid());
    }

    public void remove(PlayerEntity player) {
        if (player == null) return;
        friends.remove(player.getUuid());
    }

    public void toggle(PlayerEntity player) {
        if (player == null) return;
        UUID id = player.getUuid();
        if (friends.contains(id)) friends.remove(id);
        else friends.add(id);
    }

    public Set<UUID> getFriends() {
        return Collections.unmodifiableSet(friends);
    }
}

