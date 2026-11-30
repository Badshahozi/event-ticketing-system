package com.eventtix.service;

import com.eventtix.domain.Role;
import com.eventtix.domain.Ticket;

import java.util.List;

/** Protection Proxy (L11): customers see only their own tickets; the gate staff and the organiser check codes. */
public class SecuredTicketService implements TicketOperations {
    private final TicketOperations real;
    private final SessionContext session;

    public SecuredTicketService(TicketOperations real, SessionContext session) {
        this.real = real;
        this.session = session;
    }

    private boolean gate() { return session.role() == Role.STAFF || session.role() == Role.ADMIN; }

    private void requireGate() {
        if (!gate()) throw new AccessDeniedException("Only gate staff or an administrator can do this");
    }

    @Override public List<Ticket> mine(String owner) {
        if (!owner.equals(session.username()) && !gate()) throw new AccessDeniedException("You can only see your own tickets");
        return real.mine(owner);
    }

    @Override public List<Ticket> forEvent(String eventId) { requireGate(); return real.forEvent(eventId); }
    @Override public Ticket verify(String code) { requireGate(); return real.verify(code); }
    @Override public Ticket checkIn(String code) { requireGate(); return real.checkIn(code); }
}
