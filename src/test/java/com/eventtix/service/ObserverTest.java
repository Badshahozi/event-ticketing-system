package com.eventtix.service;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.World;
import com.eventtix.domain.Booking;
import com.eventtix.domain.EventType;
import com.eventtix.domain.Role;
import com.eventtix.domain.TixEvent;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Observer (L5): the services publish what happened; letters, the audit log and the refunds listen. */
class ObserverTest {
    private final Instant now = Instant.parse("2026-12-01T10:00:00Z");

    @Test void everySubscriberHearsEveryEvent() {
        EventPublisher p = new EventPublisher();
        List<TixEvent> a = new ArrayList<>(), b = new ArrayList<>();
        p.subscribe(a::add);
        p.subscribe(b::add);
        p.publish(new TixEvent(EventType.EVENT_CREATED, "E1", null, null, "x", now));
        assertEquals(1, a.size());
        assertEquals(1, b.size());
    }

    @Test void aBrokenListenerDoesNotStopTheOthersOrTheService() {
        EventPublisher p = new EventPublisher();
        List<TixEvent> heard = new ArrayList<>();
        p.subscribe(e -> { throw new IllegalStateException("boom"); });
        p.subscribe(heard::add);
        assertDoesNotThrow(() -> p.publish(new TixEvent(EventType.EVENT_CREATED, "E1", null, null, "x", now)));
        assertEquals(1, heard.size());
    }

    @Test void theAuditLogKeepsTheNewestFirstAndIsBounded() {
        AuditLogListener log = new AuditLogListener();
        for (int i = 0; i < 300; i++) log.on(new TixEvent(EventType.BOOKING_HELD, "E", "B" + i, "u", "n" + i, now.plusSeconds(i)));
        List<TixEvent> recent = log.recent();
        assertEquals("B299", recent.get(0).bookingId());
        assertTrue(recent.size() <= 200);
    }

    @Test void payingSendsTheETicketsToTheCustomer() {
        World w = new World();
        w.as(Role.CUSTOMER, "alice");
        Booking b = w.s.bookings().holdBest("alice", w.jazz(), 2);
        w.s.bookings().pay(b.id(), "tok_visa");
        String out = w.output();
        assertTrue(out.contains("message to alice"));
        assertTrue(out.contains("Your tickets for Spring Jazz Night"));
        assertTrue(out.contains(w.s.tickets().mine("alice").get(0).code()));
    }

    @Test void releasingAnUnpaidHoldSendsNoLetter() {
        World w = new World();
        w.as(Role.CUSTOMER, "alice");
        Booking b = w.s.bookings().holdBest("alice", w.jazz(), 1);
        w.s.bookings().cancel(b.id());
        assertFalse(w.output().contains("cancelled"), "nothing was paid, so nothing to tell");
    }

    @Test void theOrganiserHearsAboutASoldOutEvent() {
        World w = new World();
        w.as(Role.CUSTOMER, "alice");
        String jazz = w.jazz();
        while (w.event("Spring Jazz Night").seatMap().count(com.eventtix.domain.SeatStatus.AVAILABLE) > 0) {
            int left = w.event("Spring Jazz Night").seatMap().count(com.eventtix.domain.SeatStatus.AVAILABLE);
            Booking b = w.s.bookings().holdBest("alice", jazz, Math.min(6, left));
            w.s.bookings().pay(b.id(), "tok_visa");
        }
        assertTrue(w.output().contains("organiser@eventtix.local"));
    }

    @Test void everyActionLeavesATraceInTheAuditLog() {
        World w = new World();
        w.as(Role.CUSTOMER, "alice");
        Booking b = w.s.bookings().holdBest("alice", w.jazz(), 1);
        w.s.bookings().pay(b.id(), "tok_visa");
        List<EventType> types = w.s.audit().recent().stream().map(TixEvent::type).toList();
        assertTrue(types.contains(EventType.EVENT_CREATED));
        assertTrue(types.contains(EventType.BOOKING_HELD));
        assertTrue(types.contains(EventType.BOOKING_PAID));
    }
}
