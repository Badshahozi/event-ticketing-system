package com.eventtix.service;

import com.eventtix.domain.Event;

import java.util.List;

/** What a user interface may do with events. The real service and its protection proxy both implement it. */
public interface EventOperations {
    Event create(EventSpec spec);
    List<Event> list();
    Event get(String id);
    Event cancel(String id);
    List<String> layouts();
}
