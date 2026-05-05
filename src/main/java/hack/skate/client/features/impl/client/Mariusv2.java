package hack.skate.client.features.impl.client;

import hack.skate.client.Skate;
import hack.skate.client.event.Subscribe;
import hack.skate.client.event.impl.EventKey;
import hack.skate.client.features.Category;
import hack.skate.client.features.Feature;
import hack.skate.client.features.settings.impl.KeybindSetting;
import org.lwjgl.glfw.GLFW;

/**
 * Stored name: 𝐒𝐞𝐥𝐟𝐃𝐞𝐬𝐭𝐫𝐮𝐜𝐭  (Mathematical Bold block, translates to "SelfDestruct" in GUI)
 * When triggered: disables every module, clears all keybinds, destroys the ClickGUI,
 * and unregisters this module from the event bus — leaving the client inert.
 */
public final class Mariusv2 extends Feature {

    public Mariusv2() {
        super(
            "\uD835\uDC12\uD835\uDC1E\uD835\uDC25\uD835\uDC1F\uD835\uDC03\uD835\uDC1E\uD835\uDC2C\uD835\uDC2D\uD835\uDC2B\uD835\uDC2E\uD835\uDC1C\uD835\uDC2D",
            "Deinitializes all modules.",
            GLFW.GLFW_KEY_END,
            Category.CLIENT
        );
    }

    @Override
    public void onEnable() {
        // Register to event bus so the key handler fires.
        super.onEnable();
    }

    @Subscribe
    public void onKey(EventKey event) {
        if (event.getAction() != GLFW.GLFW_PRESS) return;
        if (event.getKey() != getKey()) return;
        destruct();
    }

    private void destruct() {
        // 1. Close any open screen.
        if (mc.currentScreen != null) {
            mc.setScreen(null);
        }

        // 2. Disable every enabled feature and unregister it from the event bus.
        for (Feature f : Skate.featureManager.getFeatures()) {
            if (f == this) continue;
            try {
                if (f.isEnabled()) {
                    f.setEnabled(false);
                }
                // Force-unregister even if it wasn't enabled (some register on init).
                Skate.EVENT_BUS.unregister(f);
            } catch (Exception ignored) {}
        }

        // 3. Wipe all keybinds so no hotkey can re-enable anything.
        for (Feature f : Skate.featureManager.getFeatures()) {
            try {
                if (f.keybind != null) {
                    f.keybind.setKey(-1);
                }
                f.setKey(-1);
            } catch (Exception ignored) {}
        }

        // 4. Destroy the ClickGUI screen reference so it can't be opened.
        try {
            Skate.screenManager.initialize(); // resets clickGuiScreen to null
        } catch (Exception ignored) {}

        // 5. Clear the feature list so nothing can be iterated.
        try {
            Skate.featureManager.getFeatures().clear();
        } catch (Exception ignored) {}

        // 6. Unregister self last.
        try {
            Skate.EVENT_BUS.unregister(this);
        } catch (Exception ignored) {}
    }
}
