package varcity.dev.event.impl;


import varcity.dev.event.CancellableEvent;
import varcity.dev.event.Listener;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;

public interface YawMoveFixListener extends Listener {
	void onYawMoveFix(YawMoveFixEvent event);

	class YawMoveFixEvent extends CancellableEvent<YawMoveFixListener> {
		@Getter
		@Setter
		private float yaw;

		public YawMoveFixEvent(float yaw) {
			this.yaw = yaw;
		}

		@Override
		public void fire(ArrayList<YawMoveFixListener> listeners) {
			listeners.forEach(l -> l.onYawMoveFix(this));
		}

		@Override
		public Class<YawMoveFixListener> getListenerType() {
			return YawMoveFixListener.class;
		}
	}
}

