package com.eventtix.service;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.World;
import com.eventtix.domain.Booking;
import com.eventtix.domain.Event;
import com.eventtix.domain.PromoCode;
import com.eventtix.domain.Role;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PromoAndEventServiceTest {
    private final World w = new World();
    private final String jazz = w.jazz();
    private final Instant now = w.clock.instant();

    private EventSpec spec(String layout, Instant start) {
        return new EventSpec("Late Show", "Club", "d", start, null, null, 1000, layout, 0);
    }

    @Test void newEventsGetTheirSeatMapFromTheChosenLayout() {
        w.as(Role.ADMIN, "admin");
        assertEquals(96, w.s.events().create(spec("theatre", now.plus(Duration.ofDays(3)))).seatMap().totalSeats());
        assertEquals(178, w.s.events().create(spec(" ARENA ", now.plus(Duration.ofDays(3)))).seatMap().totalSeats());
    }

    @Test void defaultsAndValidationAreApplied() {
        w.as(Role.ADMIN, "admin");
        assertEquals(6, w.s.events().create(spec("hall", now.plus(Duration.ofDays(3)))).maxSeatsPerOrder());
        assertThrows(IllegalArgumentException.class, () -> w.s.events().create(spec("stadium", now.plus(Duration.ofDays(3)))));
        assertThrows(IllegalArgumentException.class, () -> w.s.events().create(spec("hall", now.minus(Duration.ofDays(1)))));
        assertThrows(IllegalArgumentException.class, () -> w.s.events().create(new EventSpec(" ", "Club", "", now.plus(Duration.ofDays(3)), null, null, 1000, "hall", 0)));
    }

    @Test void eventsAreListedByStartTime() {
        w.as(Role.ADMIN, "admin");
        w.s.events().create(spec("hall", now.plus(Duration.ofDays(1))));
        assertEquals("Late Show", w.s.events().list().get(0).name());
    }

    @Test void anEventCanOnlyBeCancelledOnce() {
        w.as(Role.ADMIN, "admin");
        assertTrue(w.s.events().cancel(jazz).isCancelled());
        assertThrows(IllegalStateException.class, () -> w.s.events().cancel(jazz));
        assertThrows(NotFoundException.class, () -> w.s.events().cancel("EVT-none"));
    }

    @Test void promoCodesAreCreatedValidatedAndListed() {
        w.as(Role.ADMIN, "admin");
        PromoCode p = w.s.promos().create("spring15", "percent", 15, null, null, 5, null);
        assertEquals("SPRING15", p.code());
        assertTrue(w.s.promos().list().stream().anyMatch(x -> x.code().equals("SPRING15")));
        assertThrows(IllegalArgumentException.class, () -> w.s.promos().create("TOOBIG", "PERCENT", 150, null, null, 0, null));
        assertThrows(IllegalArgumentException.class, () -> w.s.promos().create("WEIRD1", "COINS", 5, null, null, 0, null));
        assertThrows(IllegalStateException.class, () -> w.s.promos().create("SPRING15", "PERCENT", 5, null, null, 0, null));
        assertThrows(NotFoundException.class, () -> w.s.promos().create("NOEVENT", "PERCENT", 5, null, null, 0, "EVT-none"));
        assertEquals(java.util.List.of("BUY_N_GET_ONE", "FIXED", "PERCENT"), w.s.promos().kinds());
    }

    private Booking held() {
        w.as(Role.CUSTOMER, "alice");
        return w.s.bookings().holdBest("alice", jazz, 2);
    }

    @Test void aCodeForAnotherEventIsRefused() {
        w.as(Role.ADMIN, "admin");
        Event hamlet = w.event("Hamlet");
        w.s.promos().create("HAMLETONLY", "PERCENT", 20, null, null, 0, hamlet.id());
        Booking b = held();
        assertThrows(IllegalArgumentException.class, () -> w.s.bookings().applyPromo(b.id(), "HAMLETONLY"));
    }

    @Test void aCodeIsRefusedBeforeItStartsAfterItEndsAndWhenUsedUp() {
        w.as(Role.ADMIN, "admin");
        w.s.promos().create("LATER", "PERCENT", 20, now.plus(Duration.ofHours(1)), null, 0, null);
        w.s.promos().create("EARLY", "PERCENT", 20, null, now.plus(Duration.ofMinutes(5)), 0, null);
        w.s.promos().create("ONCE", "PERCENT", 20, null, null, 1, null);
        Booking b = held();
        assertThrows(IllegalArgumentException.class, () -> w.s.bookings().applyPromo(b.id(), "LATER"));
        w.s.bookings().applyPromo(b.id(), "ONCE");
        w.s.bookings().pay(b.id(), "tok_visa");
        Booking second = w.s.bookings().holdBest("alice", jazz, 1);
        assertThrows(IllegalArgumentException.class, () -> w.s.bookings().applyPromo(second.id(), "ONCE"));
        w.clock.advance(Duration.ofMinutes(6));
        Booking third = w.s.bookings().holdBest("alice", jazz, 1);
        assertThrows(IllegalArgumentException.class, () -> w.s.bookings().applyPromo(third.id(), "EARLY"));
    }

    @Test void buyThreeGetOneFreeWorksOnAFourSeatOrder() {
        w.as(Role.CUSTOMER, "alice");
        Booking b = w.s.bookings().holdBest("alice", jazz, 4);
        Booking priced = w.s.bookings().applyPromo(b.id(), "GROUP3");
        assertTrue(priced.discountCents() > 0);
        assertEquals(priced.subtotalCents() - priced.discountCents(), priced.totalCents());
    }

    @Test void moneyIsShownWithTwoDecimals() {
        assertEquals("25.00", Money.format(2500));
        assertEquals("0.05", Money.format(5));
        assertEquals("1234.56", Money.format(123456));
    }
}
