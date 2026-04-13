package varcity.dev.event.impl;

import varcity.dev.event.Event;
import varcity.dev.event.Listener;
import lombok.AllArgsConstructor;
import lombok.Getter;
import java.util.ArrayList;

@AllArgsConstructor
@Getter
public class EventKey extends Event<Listener> {
    private int key;
    private int action;
    
    @Override
    public void fire(ArrayList<Listener> listeners) {
        // This event doesn't need to fire to specific listeners
    }
    
    @Override
    public Class<Listener> getListenerType() {
        return Listener.class;
    }
}
