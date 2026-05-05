package hack.skate.client.features.impl.client;

import hack.skate.client.event.Subscribe;
import hack.skate.client.event.impl.EventTick;
import hack.skate.client.features.Category;
import hack.skate.client.features.Feature;
import hack.skate.client.features.impl.render.NotificationManager;
import hack.skate.client.utils.EncryptedString;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import org.lwjgl.glfw.GLFW;

public final class Friends extends Feature {
    private boolean wasMiddleDown;

    public Friends() {
        super(EncryptedString.of("Friends").toString(), EncryptedString.of("Middle click player to add/remove friend.").toString(), -1, Category.CLIENT);
    }

    @Override
    protected boolean shouldShowKeybindSetting() {
        return false;
    }

    @Subscribe
    public void onTick(EventTick event) {
        if (mc.player == null || mc.currentScreen != null || mc.getWindow() == null) {
            return;
        }

        final boolean middleDown = GLFW.glfwGetMouseButton(
                mc.getWindow().getHandle(),
                GLFW.GLFW_MOUSE_BUTTON_MIDDLE
        ) == GLFW.GLFW_PRESS;

        if (middleDown && !wasMiddleDown) {
            handleMiddleClick();
        }
        wasMiddleDown = middleDown;
    }

    private void handleMiddleClick() {
        HitResult hit = mc.crosshairTarget;
        if (!(hit instanceof EntityHitResult entityHitResult)) {
            return;
        }

        if (!(entityHitResult.getEntity() instanceof PlayerEntity target) || target == mc.player) {
            return;
        }

        boolean added = FriendManager.toggle(target.getUuid());
        String action = added ? "Added friend: " : "Removed friend: ";
        NotificationManager.push(action + target.getName().getString());
    }
}
