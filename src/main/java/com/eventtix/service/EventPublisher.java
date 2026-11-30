package com.eventtix.service;

import com.eventtix.domain.TixEvent;
import com.eventtix.domain.TixEventListener;

import java.util.ArrayList;
import java.util.List;

/** Subject of the Observer pattern (L5). Services publish facts; listeners react. */
public class EventPublisher {
    private final List<TixEventListener> listeners = new ArrayList<>();

    public void subscribe(TixEventListener listener) { listeners.add(listener); }

    public void publish(TixEvent event) {
        for (TixEventListener l : List.copyOf(listeners)) {
            try {
                l.on(event);
            } catch (RuntimeException e) {
                // A broken listener (for example a full disk for the outbox) must never undo a booking.
                System.err.println("Listener " + l.getClass().getSimpleName() + " failed: " + e.getMessage());
            }
        }
    }
}
