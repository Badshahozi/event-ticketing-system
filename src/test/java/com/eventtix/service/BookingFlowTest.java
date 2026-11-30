package com.eventtix.service;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.World;
import com.eventtix.domain.Booking;
import com.eventtix.domain.BookingState;
import com.eventtix.domain.Event;
import com.eventtix.domain.Role;
import com.eventtix.domain.SeatStatus;
import com.eventtix.domain.Ticket;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The whole purchase: choose seats, hold, promo, pay, tickets, cancel, expire. Uses a clock that the test moves. */
class BookingFlowTest {
    private final World w = new World();
    private final String jazz = w.jazz();

    private List<String> seats(int n) {
        w.as(Role.CUSTOMER, "alice");
        return w.s.events().get(jazz).seatMap().rows().get(0).children().stream().limit(n).map(c -> c.id()).toList();
    }

    private Booking hold(String user, int n) {
        List<String> ids = seats(n);
        w.as(Role.CUSTOMER, user);
        return w.s.bookings().hold(user, jazz, ids);
    }

    private Event jazzEvent() { return w.s.events().get(jazz); }

    @Test void holdingSeatsMarksThemHeldAndPricesTheOrder() {
        Booking b = hold("alice", 2);
        assertEquals(BookingState.HELD, b.state());
        assertEquals(2, jazzEvent().seatMap().count(SeatStatus.HELD));
        assertEquals(12000, b.subtotalCents(), "the first row of the hall is VIP: 2 x 60.00");
        assertEquals(w.clock.instant().plus(Duration.ofMinutes(10)), b.hold().expiresAt());
    }

    @Test void payingSellsTheSeatsAndIssuesOneTicketPerSeat() {
        Booking b = hold("alice", 2);
        Booking paid = w.s.bookings().pay(b.id(), "tok_visa");
        assertEquals(BookingState.PAID, paid.state());
        assertEquals(2, jazzEvent().seatMap().count(SeatStatus.SOLD));
        List<Ticket> mine = w.s.tickets().mine("alice");
        assertEquals(2, mine.size());
        for (Ticket t : mine) assertTrue(t.code().startsWith("TKT-"));
        assertEquals(2, mine.stream().map(Ticket::code).distinct().count(), "codes are unique");
    }

    @Test void aDeclinedCardKeepsTheHoldSoTheCustomerCanTryAgain() {
        Booking b = hold("alice", 1);
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> w.s.bookings().pay(b.id(), "tok_declined"));
        assertTrue(e.getMessage().contains("declined"));
        assertEquals(BookingState.HELD, w.s.bookings().get(b.id()).state());
        assertEquals(BookingState.PAID, w.s.bookings().pay(b.id(), "tok_visa").state());
    }

    @Test void aBrokenGatewayIsReportedAndNothingIsSold() {
        Booking b = hold("alice", 1);
        assertThrows(RuntimeException.class, () -> w.s.bookings().pay(b.id(), "tok_error"));
        assertEquals(0, jazzEvent().seatMap().count(SeatStatus.SOLD));
        assertEquals(BookingState.HELD, w.s.bookings().get(b.id()).state());
    }

    @Test void aBookingCannotBePaidTwice() {
        Booking b = hold("alice", 1);
        w.s.bookings().pay(b.id(), "tok_visa");
        assertThrows(IllegalStateException.class, () -> w.s.bookings().pay(b.id(), "tok_visa"));
        assertEquals(1, w.s.tickets().mine("alice").size());
    }

    @Test void twoCustomersCannotHoldTheSameSeat() {
        List<String> ids = seats(1);
        w.as(Role.CUSTOMER, "alice");
        w.s.bookings().hold("alice", jazz, ids);
        w.as(Role.CUSTOMER, "bob");
        assertThrows(IllegalStateException.class, () -> w.s.bookings().hold("bob", jazz, ids));
    }

    @Test void aHoldThatRunsOutReleasesTheSeatsForSomeoneElse() {
        List<String> ids = seats(2);
        Booking b = hold("alice", 2);
        w.clock.advance(Duration.ofMinutes(10));
        assertEquals(1, w.s.bookings().expireHolds());
        assertEquals(BookingState.EXPIRED, w.s.bookings().get(b.id()).state());
        assertEquals(0, jazzEvent().seatMap().count(SeatStatus.HELD));
        w.as(Role.CUSTOMER, "bob");
        assertEquals(BookingState.HELD, w.s.bookings().hold("bob", jazz, ids).state());
    }

    @Test void payingAnExpiredHoldIsRefusedWithAHelpfulMessage() {
        Booking b = hold("alice", 1);
        w.clock.advance(Duration.ofMinutes(11));
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> w.s.bookings().pay(b.id(), "tok_visa"));
        assertTrue(e.getMessage().contains("expired"));
    }

    @Test void cancellingAHeldBookingReleasesTheSeats() {
        Booking b = hold("alice", 2);
        w.s.bookings().cancel(b.id());
        assertEquals(BookingState.CANCELLED, w.s.bookings().get(b.id()).state());
        assertEquals(40, jazzEvent().seatMap().count(SeatStatus.AVAILABLE));
    }

    @Test void cancellingAPaidBookingRefundsItVoidsTicketsAndFreesTheSeats() {
        Booking b = hold("alice", 2);
        w.s.bookings().pay(b.id(), "tok_visa");
        w.s.bookings().cancel(b.id());
        assertEquals(40, jazzEvent().seatMap().count(SeatStatus.AVAILABLE));
        assertTrue(w.s.tickets().mine("alice").stream().allMatch(Ticket::isVoided));
        assertTrue(w.output().contains("Refund: "), "the customer is told about the refund");
    }

    @Test void aPaidBookingCannotBeCancelledAfterTheEventStarted() {
        Booking b = hold("alice", 1);
        w.s.bookings().pay(b.id(), "tok_visa");
        w.clock.advance(Duration.ofDays(30));
        assertThrows(IllegalStateException.class, () -> w.s.bookings().cancel(b.id()));
    }

    @Test void aCustomerMayHoldOnlyThreeUnpaidBookings() {
        w.as(Role.CUSTOMER, "alice");
        for (int i = 0; i < 3; i++) w.s.bookings().holdBest("alice", jazz, 1);
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> w.s.bookings().holdBest("alice", jazz, 1));
        assertTrue(e.getMessage().contains("unpaid"));
    }

    @Test void bestAvailableHoldsSeatsNextToEachOther() {
        w.as(Role.CUSTOMER, "alice");
        Booking b = w.s.bookings().holdBest("alice", jazz, 3);
        assertEquals(3, b.seatIds().size());
    }

    @Test void promoCodesLowerTheTotalAndAreCountedOnlyWhenPaid() {
        Booking b = hold("alice", 2);
        Booking withPromo = w.s.bookings().applyPromo(b.id(), "welcome10");
        assertEquals(1200, withPromo.discountCents());
        assertEquals(10800, withPromo.totalCents());
        w.as(Role.ADMIN, "admin");
        assertEquals(0, w.s.promos().list().stream().filter(p -> p.code().equals("WELCOME10")).findFirst().orElseThrow().usedCount());
        w.as(Role.CUSTOMER, "alice");
        w.s.bookings().pay(b.id(), "tok_visa");
        w.as(Role.ADMIN, "admin");
        assertEquals(1, w.s.promos().list().stream().filter(p -> p.code().equals("WELCOME10")).findFirst().orElseThrow().usedCount());
    }

    @Test void aPromoCanBeRemovedWithAnEmptyCode() {
        Booking b = hold("alice", 1);
        w.s.bookings().applyPromo(b.id(), "WELCOME10");
        assertEquals(0, w.s.bookings().applyPromo(b.id(), "").discountCents());
    }

    @Test void anUnknownPromoCodeIsRefused() {
        Booking b = hold("alice", 1);
        assertThrows(IllegalArgumentException.class, () -> w.s.bookings().applyPromo(b.id(), "NOPE123"));
    }

    @Test void aPromoCannotChangeAfterPayment() {
        Booking b = hold("alice", 1);
        w.s.bookings().pay(b.id(), "tok_visa");
        assertThrows(IllegalStateException.class, () -> w.s.bookings().applyPromo(b.id(), "WELCOME10"));
    }

    @Test void aFreeOrderNeedsNoPayment() {
        w.as(Role.ADMIN, "admin");
        w.s.promos().create("EVERYTHING", "PERCENT", 100, null, null, 0, null);
        Booking b = hold("alice", 1);
        w.s.bookings().applyPromo(b.id(), "EVERYTHING");
        assertEquals(0, w.s.bookings().get(b.id()).totalCents());
        assertEquals(BookingState.PAID, w.s.bookings().pay(b.id(), null).state());
    }

    @Test void soldOutIsAnnouncedWhenTheLastSeatIsPaid() {
        w.as(Role.CUSTOMER, "alice");
        Event e = jazzEvent();
        int paidSoFar = 0;
        while (e.seatMap().count(SeatStatus.AVAILABLE) > 0) {
            int n = Math.min(e.maxSeatsPerOrder(), e.seatMap().count(SeatStatus.AVAILABLE));
            Booking b = w.s.bookings().holdBest("alice", jazz, n);
            w.s.bookings().pay(b.id(), "tok_visa");
            paidSoFar += n;
        }
        assertEquals(40, paidSoFar);
        assertTrue(w.s.audit().recent().stream().anyMatch(x -> x.type().name().equals("EVENT_SOLD_OUT")));
    }

    @Test void cancellingTheEventCancelsAndRefundsEveryBooking() {
        Booking paid = hold("alice", 2);
        w.s.bookings().pay(paid.id(), "tok_visa");
        w.as(Role.CUSTOMER, "bob");
        Booking held = w.s.bookings().holdBest("bob", jazz, 1);
        w.as(Role.ADMIN, "admin");
        w.s.events().cancel(jazz);
        assertEquals(BookingState.CANCELLED, w.s.bookings().get(paid.id()).state());
        assertEquals(BookingState.CANCELLED, w.s.bookings().get(held.id()).state());
        assertEquals(40, jazzEvent().seatMap().count(SeatStatus.AVAILABLE));
        w.as(Role.CUSTOMER, "alice");
        assertTrue(w.s.tickets().mine("alice").stream().allMatch(Ticket::isVoided));
        assertTrue(w.output().contains("The event was cancelled"));
    }
}
