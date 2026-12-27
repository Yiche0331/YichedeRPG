package com.yichede.yichederrpg.api.event;

public abstract class RPGEvent {
    
    private boolean cancelled = false;
    
    public boolean isCancelled() {
        return cancelled;
    }
    
    public void setCancelled(boolean cancelled) {
        if (isCancellable()) {
            this.cancelled = cancelled;
        }
    }
    
    public boolean isCancellable() {
        return false;
    }
}

