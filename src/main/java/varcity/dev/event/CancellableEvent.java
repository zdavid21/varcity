package varcity.dev.event;

public abstract class CancellableEvent<T extends Listener> extends Event<T> {
    private boolean isCancelled = false;

    public void cancel() {
        isCancelled = true;
    }
    
    @Override
    public boolean isCancelled() {
        return isCancelled;
    }
    
    @Override
    public void setCancelled(boolean cancelled) {
        this.isCancelled = cancelled;
    }
}