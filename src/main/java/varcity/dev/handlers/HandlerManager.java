package varcity.dev.handlers;

import varcity.dev.Varcity;
import varcity.dev.handlers.impl.KeyHandler;
import lombok.Getter;

import java.util.ArrayList;

public class HandlerManager {
    @Getter
    private final ArrayList<Handler> handlers = new ArrayList<>();

    public void initialize() {
        handlers.add(new KeyHandler());

        for (Handler handler : handlers) {
            Varcity.EVENT_BUS.register(handler);
        }
    }
}