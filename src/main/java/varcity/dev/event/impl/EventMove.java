package varcity.dev.event.impl;

import varcity.dev.event.Event;
import varcity.dev.event.EventPhase;
import varcity.dev.event.Listener;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import java.util.ArrayList;

@AllArgsConstructor
@Getter
@Setter
public class EventMove extends Event<Listener> {
    private EventPhase phase;
    private double x, y, z;
    private boolean onGround;
    private double yaw, pitch;
    
    @Override
    public void fire(ArrayList<Listener> listeners) {
        // This event doesn't need to fire to specific listeners
    }
    
    @Override
    public Class<Listener> getListenerType() {
        return Listener.class;
    }
}
