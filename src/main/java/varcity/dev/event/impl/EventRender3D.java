package varcity.dev.event.impl;

import varcity.dev.event.Event;
import varcity.dev.event.Listener;
import net.minecraft.client.util.math.MatrixStack;
import java.util.ArrayList;

public class EventRender3D extends Event<Listener> {
    
    private final MatrixStack matrices;
    private final float tickDelta;
    
    public EventRender3D(MatrixStack matrices, float tickDelta) {
        this.matrices = matrices;
        this.tickDelta = tickDelta;
    }
    
    public MatrixStack getMatrices() {
        return matrices;
    }
    
    public float getTickDelta() {
        return tickDelta;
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
