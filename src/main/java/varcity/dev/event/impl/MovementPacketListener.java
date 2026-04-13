package varcity.dev.event.impl;

import varcity.dev.event.Event;
import varcity.dev.event.Listener;
import lombok.Getter;
import lombok.AllArgsConstructor;

import java.util.ArrayList;

public interface MovementPacketListener extends Listener {
    void onSendMovementPackets();

    @AllArgsConstructor
    @Getter
    class MovementPacketEvent extends Event<MovementPacketListener> {
        private double x, y, z;
        private float yaw, pitch;
        private boolean onGround;
        
        @Override
        public void fire(ArrayList<MovementPacketListener> listeners) {
            listeners.forEach(MovementPacketListener::onSendMovementPackets);
        }

        @Override
        public Class<MovementPacketListener> getListenerType() {
            return MovementPacketListener.class;
        }
    }
}
