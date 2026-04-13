package varcity.dev.handlers.impl;

import varcity.dev.Varcity;
import varcity.dev.event.Subscribe;
import varcity.dev.event.impl.EventKey;
import varcity.dev.features.Feature;
import varcity.dev.handlers.Handler;
import org.lwjgl.glfw.GLFW;

public class KeyHandler extends Handler {
    @Subscribe
    public void onKey(EventKey event) {
        if (mc.currentScreen != null)
            return;

        if (event.getAction() != GLFW.GLFW_PRESS)
            return;

        for (Feature feature : Varcity.featureManager.getFeatures()) {
            if (feature.getKey() == event.getKey()) {
                feature.toggle();
            }
        }
    }
}
