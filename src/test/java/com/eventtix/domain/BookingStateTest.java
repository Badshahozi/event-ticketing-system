package com.eventtix.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** State (L8): what a booking may do depends on its state, and the states decide it, not a pile of if statements. */
class BookingStateTest {
    private static Booking booking() {
        Seat seat = new Seat("s1", "A1", SeatCategory.STANDARD);
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new Booking("BK-1", "EVT-1", "alice", List.of("s1"), Hold.place("BK-1", List.of(seat), now.plusSeconds(600)), now, 2500);
    }

    @Test void heldBookingsCanBePaidCancelledOrExpire() {
        assertEquals(BookingState.PAID, BookingState.HELD.pay());
        assertEquals(BookingState.CANCELLED, BookingState.HELD.cancel());
        assertEquals(BookingState.EXPIRED, BookingState.HELD.expire());
    }

    @Test void paidBookingsCanOnlyBeCancelled() {
        assertEquals(BookingState.CANCELLED, BookingState.PAID.cancel());
        assertThrows(IllegalStateException.class, BookingState.PAID::pay);
        assertThrows(IllegalStateException.class, BookingState.PAID::expire);
    }

    @Test void finishedBookingsRefuseEverything() {
        for (BookingState s : new BookingState[] {BookingState.CANCELLED, BookingState.EXPIRED}) {
            assertThrows(IllegalStateException.class, s::pay);
            assertThrows(IllegalStateException.class, s::cancel);
            assertThrows(IllegalStateException.class, s::expire);
        }
    }

    @Test void anExpiredBookingExplainsWhatToDo() {
        IllegalStateException e = assertThrows(IllegalStateException.class, BookingState.EXPIRED::pay);
        assertTrue(e.getMessage().contains("expired"));
    }

    @Test void onlyHeldAndPaidBookingsAreActive() {
        assertTrue(BookingState.HELD.isActive());
        assertTrue(BookingState.PAID.isActive());
        assertFalse(BookingState.CANCELLED.isActive());
        assertFalse(BookingState.EXPIRED.isActive());
    }

    @Test void theBookingFollowsTheState() {
        Booking b = booking();
        b.markPaid("PAY-1", Instant.parse("2026-12-01T10:01:00Z"));
        assertEquals(BookingState.PAID, b.state());
        assertEquals("PAY-1", b.paymentRef());
        assertThrows(IllegalStateException.class, () -> b.markPaid("PAY-2", Instant.now()));
        b.markCancelled();
        assertEquals(BookingState.CANCELLED, b.state());
    }

    @Test void aPromoLowersTheTotalButNeverBelowZero() {
        Booking b = booking();
        b.setPromo("SAVE", 500);
        assertEquals(2000, b.totalCents());
        assertEquals("SAVE", b.promoCode());
        assertThrows(IllegalArgumentException.class, () -> b.setPromo("X", 99999));
    }
}
