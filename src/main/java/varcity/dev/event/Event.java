package varcity.dev.event;

import lombok.Setter;
import lombok.Getter;
import java.util.ArrayList;

@Setter
@Getter
public abstract class Event<T extends Listener> {
    private boolean cancelled = false;
    
    public abstract void fire(ArrayList<T> listeners);
    public abstract Class<T> getListenerType();
    
    public boolean isCancelled() {
        return cancelled;
    }
    
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }
}
