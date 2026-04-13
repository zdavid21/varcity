package varcity.dev.event.impl;

import varcity.dev.event.CancellableEvent;
import varcity.dev.event.Listener;

import java.util.ArrayList;

public interface JumpListener extends Listener {

    void onJump(JumpEvent event);

    class JumpEvent extends CancellableEvent<JumpListener>{

        public float yaw;
        public JumpEvent(float yaw){
            this.yaw = yaw;
        }

        @Override
        public void fire(ArrayList<JumpListener> listeners) {
            listeners.forEach(e -> e.onJump(this));
        }

        @Override
        public Class<JumpListener> getListenerType() {
            return JumpListener.class;
        }
    }
}