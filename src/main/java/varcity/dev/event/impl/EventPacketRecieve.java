package varcity.dev.event.impl;

import varcity.dev.event.Event;
import varcity.dev.event.Listener;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.minecraft.network.packet.Packet;
import java.util.ArrayList;

@Getter
@AllArgsConstructor
public class EventPacketRecieve extends Event<Listener> {
    private Packet<?> packet;
    
    @Override
    public void fire(ArrayList<Listener> listeners) {
        // This event doesn't need to fire to specific listeners
    }
    
    @Override
    public Class<Listener> getListenerType() {
        return Listener.class;
    }
}
