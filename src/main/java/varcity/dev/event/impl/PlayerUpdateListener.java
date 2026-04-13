package varcity.dev.event.impl;

import varcity.dev.event.CancellableEvent;
import varcity.dev.event.Event;
import varcity.dev.event.Listener;
import varcity.dev.event.EventPhase;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;

public interface PlayerUpdateListener extends Listener {
    void onPlayerUpdate(PlayerUpdateEvent event);

    class PlayerUpdateEvent extends CancellableEvent<PlayerUpdateListener> {
        @Getter
        @Setter
        private float yaw,pitch;
        
        @Getter
        @Setter
        private EventPhase stage;
        
        public PlayerUpdateEvent(float yaw, float pitch) {
            this.yaw = yaw;
            this.pitch = pitch;
        }
        
        @Override
        public void fire(ArrayList<PlayerUpdateListener> listeners) {
            listeners.forEach(l -> l.onPlayerUpdate(this));
        }

        @Override
        public Class<PlayerUpdateListener> getListenerType() {
            return PlayerUpdateListener.class;
        }
    }

}
