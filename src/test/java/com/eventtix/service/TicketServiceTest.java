package com.eventtix.service;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.World;
import com.eventtix.domain.Booking;
import com.eventtix.domain.Role;
import com.eventtix.domain.Ticket;
import org.junit.jupiter.api.Test;

class TicketServiceTest {
    private final World w = new World();

    private Ticket oneTicket() {
        w.as(Role.CUSTOMER, "alice");
        Booking b = w.s.bookings().holdBest("alice", w.jazz(), 1);
        w.s.bookings().pay(b.id(), "tok_visa");
        return w.s.tickets().mine("alice").get(0);
    }

    @Test void staffCanVerifyAndCheckInATicketOnce() {
        Ticket t = oneTicket();
        w.as(Role.STAFF, "gate");
        assertFalse(w.s.tickets().verify(t.code()).isUsed());
        assertTrue(w.s.tickets().checkIn(t.code()).isUsed());
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> w.s.tickets().checkIn(t.code()));
        assertTrue(e.getMessage().contains("already used"));
    }

    @Test void codesAreFoundWithoutCaringAboutCaseOrSpaces() {
        Ticket t = oneTicket();
        w.as(Role.STAFF, "gate");
        assertEquals(t.code(), w.s.tickets().verify("  " + t.code().toLowerCase() + " ").code());
    }

    @Test void anUnknownCodeIsNotFound() {
        w.as(Role.STAFF, "gate");
        assertThrows(NotFoundException.class, () -> w.s.tickets().verify("TKT-NOTREAL"));
    }

    @Test void aVoidedTicketIsRefusedAtTheGate() {
        Ticket t = oneTicket();
        Booking b = w.s.bookings().forCustomer("alice").get(0);
        w.s.bookings().cancel(b.id());
        w.as(Role.STAFF, "gate");
        assertThrows(IllegalStateException.class, () -> w.s.tickets().checkIn(t.code()));
    }

    @Test void theEventSeesAllItsTickets() {
        oneTicket();
        w.as(Role.STAFF, "gate");
        assertEquals(1, w.s.tickets().forEvent(w.jazz()).size());
    }
}
