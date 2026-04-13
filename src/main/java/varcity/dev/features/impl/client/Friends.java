package varcity.dev.features.impl.client;

import varcity.dev.Varcity;
import varcity.dev.event.Subscribe;
import varcity.dev.event.impl.EventTick;
import varcity.dev.features.Category;
import varcity.dev.features.Feature;
import varcity.dev.features.FeatureInfo;
import varcity.dev.features.settings.impl.BoolSetting;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;

@FeatureInfo(name = "Friends", description = "Middle click players to toggle friend", category = Category.CLIENT)
public final class Friends extends Feature {
    private final BoolSetting middleClickToggle = new BoolSetting("Middle Click Toggle", true);

    private boolean wasMiddleDown = false;

    public Friends() {
        addSettings(middleClickToggle);
    }

    @Subscribe
    public void onTick(EventTick event) {
        if (!middleClickToggle.getValue()) return;
        if (mc.player == null || mc.world == null) return;
        if (mc.currentScreen != null) {
            wasMiddleDown = false;
            return;
        }

        boolean down = GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
        if (!down) {
            wasMiddleDown = false;
            return;
        }
        if (wasMiddleDown) return;
        wasMiddleDown = true;

        if (!(mc.crosshairTarget instanceof EntityHitResult ehr)) return;
        if (!(ehr.getEntity() instanceof PlayerEntity player)) return;
        if (player == mc.player) return;

        Varcity.friendManager.toggle(player);
    }
}

