package varcity.dev.event.impl;

import varcity.dev.event.Event;
import varcity.dev.event.Listener;
import java.util.ArrayList;

public class EventTick extends Event<Listener> {
    @Override
    public void fire(ArrayList<Listener> listeners) {
        // This event doesn't need to fire to specific listeners
    }
    
    @Override
    public Class<Listener> getListenerType() {
        return Listener.class;
    }
}