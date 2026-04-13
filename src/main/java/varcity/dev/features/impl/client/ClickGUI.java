package varcity.dev.features.impl.client;

import varcity.dev.Varcity;
import varcity.dev.features.Category;
import varcity.dev.features.Feature;
import varcity.dev.features.FeatureInfo;
import org.lwjgl.glfw.GLFW;

@FeatureInfo(name = "ClickGUI", description = "Crazy gui", category = Category.CLIENT, key = GLFW.GLFW_KEY_RIGHT_SHIFT)
public class ClickGUI extends Feature {
    @Override
    public void onEnable() {
        super.onEnable();
        Varcity.screenManager.displayClickGUI();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        // Close screen when toggled off (Right Shift again).
        if (Varcity.screenManager.isClickGUIOpen()) {
            Varcity.screenManager.closeAllScreens();
        }
    }
}
