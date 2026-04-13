package varcity.dev.event.impl;

import varcity.dev.event.Event;
import varcity.dev.event.Listener;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import java.util.ArrayList;

@AllArgsConstructor
@Getter
public class EventRender2D extends Event<Listener> {
    private int scaledWidth, scaledHeight;
    private MatrixStack matrixStack;
    private float tickDelta;
    private DrawContext context;
    
    @Override
    public void fire(ArrayList<Listener> listeners) {
        // This event doesn't need to fire to specific listeners
    }
    
    @Override
    public Class<Listener> getListenerType() {
        return Listener.class;
    }
}
