package com.eventtix.service;

import com.eventtix.domain.TixEvent;
import com.eventtix.domain.TixEventListener;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/** Observer (L5): keeps the last events in memory so the organiser can see what happened. */
public class AuditLogListener implements TixEventListener {
    static final int MAX = 200;
    private final Deque<TixEvent> log = new ArrayDeque<>();

    @Override public synchronized void on(TixEvent event) {
        log.addFirst(event);
        while (log.size() > MAX) log.removeLast();
    }

    /** Newest first. */
    public synchronized List<TixEvent> recent() {
        List<TixEvent> copy = new ArrayList<>(log);
        return Collections.unmodifiableList(copy);
    }
}
