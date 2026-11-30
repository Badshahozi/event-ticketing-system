package com.eventtix.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Memento (L13): a hold remembers how each seat was, so it can be undone exactly (cancel, expiry, half-failed hold). */
class SeatHoldMementoTest {
    private final Instant now = Instant.parse("2026-12-01T10:00:00Z");

    private static SeatGroup row() {
        SeatGroup g = new SeatGroup("r", "Row A");
        for (int i = 1; i <= 4; i++) g.add(new Seat("r-" + i, "A" + i, SeatCategory.STANDARD));
        return g;
    }

    private static Seat seat(SeatGroup g, int i) { return g.findSeat("r-" + i).orElseThrow(); }

    @Test void aHoldMarksSeatsAsHeldForOneBooking() {
        SeatGroup g = row();
        Hold.place("B1", List.of(seat(g, 1), seat(g, 2)), now.plusSeconds(600));
        assertEquals(SeatStatus.HELD, seat(g, 1).status());
        assertEquals("B1", seat(g, 1).holder());
        assertEquals(2, g.count(SeatStatus.HELD));
    }

    @Test void releaseRestoresTheSeatsExactly() {
        SeatGroup g = row();
        Hold h = Hold.place("B1", List.of(seat(g, 1), seat(g, 2)), now.plusSeconds(600));
        h.release(g);
        assertEquals(4, g.count(SeatStatus.AVAILABLE));
        assertNull(seat(g, 1).holder());
    }

    @Test void aHoldIsAllOrNothing() {
        SeatGroup g = row();
        seat(g, 3).hold("OTHER");
        assertThrows(IllegalStateException.class, () -> Hold.place("B1", List.of(seat(g, 1), seat(g, 2), seat(g, 3)), now.plusSeconds(600)));
        assertEquals(SeatStatus.AVAILABLE, seat(g, 1).status(), "seats taken before the failure are given back");
        assertEquals(SeatStatus.AVAILABLE, seat(g, 2).status());
        assertEquals("OTHER", seat(g, 3).holder(), "the other booking is untouched");
    }

    @Test void releaseDoesNotTouchSeatsOfOtherBookings() {
        SeatGroup g = row();
        Hold mine = Hold.place("B1", List.of(seat(g, 1)), now.plusSeconds(600));
        Hold other = Hold.place("B2", List.of(seat(g, 2)), now.plusSeconds(600));
        mine.release(g);
        assertEquals(SeatStatus.AVAILABLE, seat(g, 1).status());
        assertEquals(SeatStatus.HELD, seat(g, 2).status());
        assertNotNull(other);
    }

    @Test void aHoldExpiresAtItsEndTime() {
        Hold h = Hold.place("B1", List.of(seat(row(), 1)), now.plusSeconds(600));
        assertFalse(h.expired(now));
        assertFalse(h.expired(now.plusSeconds(599)));
        assertTrue(h.expired(now.plusSeconds(600)));
    }

    @Test void onlyTheHoldingBookingCanSellASeat() {
        Seat s = seat(row(), 1);
        s.hold("B1");
        assertThrows(IllegalStateException.class, () -> s.sell("B2"));
        s.sell("B1");
        assertEquals(SeatStatus.SOLD, s.status());
        assertThrows(IllegalStateException.class, () -> s.hold("B3"));
    }

    @Test void aSeatCannotBeSoldWithoutAHold() {
        Seat s = seat(row(), 1);
        assertThrows(IllegalStateException.class, () -> s.sell("B1"));
    }

    @Test void mementoSaveAndRestoreRoundTrip() {
        Seat s = seat(row(), 1);
        Seat.Memento m = s.save();
        s.hold("B1");
        s.restore(m);
        assertEquals(SeatStatus.AVAILABLE, s.status());
    }
}
