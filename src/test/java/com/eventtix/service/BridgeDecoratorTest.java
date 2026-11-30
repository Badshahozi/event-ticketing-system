package com.eventtix.service;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.World;
import com.eventtix.domain.Booking;
import com.eventtix.domain.Event;
import com.eventtix.domain.Role;
import com.eventtix.domain.Ticket;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Bridge (L11): what a message says and how it is delivered vary separately. Decorator (L4): a channel can be wrapped. */
class BridgeDecoratorTest {
    private static final class Recording implements DeliveryChannel {
        final List<String> sent = new ArrayList<>();
        @Override public void deliver(String recipient, String subject, String body) { sent.add(recipient + "|" + subject + "|" + body); }
    }

    private final World w = new World();
    private final String jazz = w.jazz();

    private Booking paidBooking() {
        w.as(Role.CUSTOMER, "alice");
        Booking b = w.s.bookings().holdBest("alice", jazz, 2);
        return w.s.bookings().pay(b.id(), "tok_visa");
    }

    @Test void theSameMessageGoesThroughAnyChannel() {
        Booking b = paidBooking();
        Event e = w.s.events().get(jazz);
        List<Ticket> tickets = w.s.tickets().mine("alice");
        Recording a = new Recording(), c = new Recording();
        new ETicketMessage(a, e, b, tickets).sendTo("alice");
        new ETicketMessage(c, e, b, tickets).sendTo("alice");
        assertEquals(a.sent, c.sent);
        assertTrue(a.sent.get(0).contains(tickets.get(0).code()));
    }

    @Test void differentMessagesUseTheSameChannel() {
        Booking b = paidBooking();
        Event e = w.s.events().get(jazz);
        Recording ch = new Recording();
        new CancellationMessage(ch, e, b, "You cancelled it.").sendTo("alice");
        new OrganizerNoticeMessage(ch, e, "Sold out").sendTo("boss");
        assertEquals(2, ch.sent.size());
        assertTrue(ch.sent.get(0).contains("cancelled"));
        assertTrue(ch.sent.get(1).contains("Sold out"));
    }

    @Test void theETicketListsEverySeatAndCode() {
        Booking b = paidBooking();
        Event e = w.s.events().get(jazz);
        List<Ticket> tickets = w.s.tickets().mine("alice");
        String body = new ETicketMessage(new Recording(), e, b, tickets).body();
        for (Ticket t : tickets) assertTrue(body.contains(t.code()));
        assertEquals("Your tickets for Spring Jazz Night", new ETicketMessage(new Recording(), e, b, tickets).subject());
    }

    @Test void theDecoratorAddsATimeWithoutChangingTheRest() {
        Recording inner = new Recording();
        Clock fixed = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        new TimestampedChannel(inner, fixed).deliver("alice", "Hi", "Body text");
        assertEquals("alice|Hi|Sent at 2026-12-01T10:00:00Z\nBody text", inner.sent.get(0));
    }

    @Test void decoratorsCanBeStacked() {
        Recording inner = new Recording();
        Clock fixed = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        DeliveryChannel twice = new TimestampedChannel(new TimestampedChannel(inner, fixed), fixed);
        twice.deliver("a", "s", "b");
        assertEquals(2, inner.sent.get(0).split("Sent at").length - 1);
    }
}
