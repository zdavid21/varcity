package varcity.dev.event;

import varcity.dev.Varcity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * EventManager - Wrapper around EventBus for backward compatibility
 * This class provides a centralized way to manage events and listeners
 */
public class EventManager {
    
    private static final Map<Class<?>, List<Object>> listeners = new HashMap<>();
    
    /**
     * Fire an event to all registered listeners
     */
    public static void fire(Event event) {
        Varcity.EVENT_BUS.post(event);
    }
    
    /**
     * Add a listener for a specific event type
     */
    public static <T> void add(Class<T> eventType, T listener) {
        listeners.computeIfAbsent(eventType, k -> new ArrayList<>()).add(listener);
        
        // Also register with EventBus if it implements Subscriber
        if (listener instanceof Subscriber) {
            Varcity.EVENT_BUS.register((Subscriber) listener);
        }
    }
    
    /**
     * Remove a listener for a specific event type
     */
    public static <T> void remove(Class<T> eventType, T listener) {
        List<Object> eventListeners = listeners.get(eventType);
        if (eventListeners != null) {
            eventListeners.remove(listener);
        }
        
        // Also unregister from EventBus if it implements Subscriber
        if (listener instanceof Subscriber) {
            Varcity.EVENT_BUS.unregister((Subscriber) listener);
        }
    }
    
    /**
     * Get all listeners for a specific event type
     */
    public static <T> List<T> getListeners(Class<T> eventType) {
        List<Object> eventListeners = listeners.get(eventType);
        if (eventListeners != null) {
            return eventListeners.stream()
                .filter(eventType::isInstance)
                .map(eventType::cast)
                .toList();
        }
        return new ArrayList<>();
    }
    
    /**
     * Clear all listeners
     */
    public static void clear() {
        listeners.clear();
    }
    
    /**
     * Check if a listener is registered for a specific event type
     */
    public static <T> boolean hasListener(Class<T> eventType, T listener) {
        List<Object> eventListeners = listeners.get(eventType);
        return eventListeners != null && eventListeners.contains(listener);
    }
} 