package com.eventtix.domain;

/** Observer (L5): the services publish {@link TixEvent}s and do not know who listens. */
public interface TixEventListener {
    void on(TixEvent event);
}
