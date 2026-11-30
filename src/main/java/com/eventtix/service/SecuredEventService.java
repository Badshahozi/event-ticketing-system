package com.eventtix.service;

import com.eventtix.domain.Event;
import com.eventtix.domain.Role;

import java.util.List;

/** Protection Proxy (L11): only the organiser creates or cancels events. Everyone signed in may look. */
public class SecuredEventService implements EventOperations {
    private final EventOperations real;
    private final SessionContext session;

    public SecuredEventService(EventOperations real, SessionContext session) {
        this.real = real;
        this.session = session;
    }

    private void admin(String what) {
        if (session.role() != Role.ADMIN) throw new AccessDeniedException("Only an administrator can " + what);
    }

    @Override public Event create(EventSpec spec) { admin("create events"); return real.create(spec); }
    @Override public List<Event> list() { return real.list(); }
    @Override public Event get(String id) { return real.get(id); }
    @Override public Event cancel(String id) { admin("cancel events"); return real.cancel(id); }
    @Override public List<String> layouts() { return real.layouts(); }
}
