package varcity.dev.event.impl;

import net.minecraft.client.gui.DrawContext;
import varcity.dev.event.Event;
import varcity.dev.event.Listener;

import java.util.ArrayList;

/**
 * Compatibility-style HUD render event (matches older "HudEvent" patterns).
 * Fired every InGameHud render tick.
 */
public final class HudEvent extends Event<Listener> {
    private final DrawContext context;
    private final float delta;

    public HudEvent(DrawContext context, float delta) {
        this.context = context;
        this.delta = delta;
    }

    public DrawContext getContext() {
        return context;
    }

    public float getDelta() {
        return delta;
    }

    @Override
    public void fire(ArrayList<Listener> listeners) {
        // This event doesn't need to fire to specific listeners
    }

    @Override
    public Class<Listener> getListenerType() {
        return Listener.class;
    }
}

