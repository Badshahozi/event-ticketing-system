package com.eventtix.service;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.World;
import com.eventtix.domain.Event;
import com.eventtix.domain.Seat;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Chain of Responsibility (L12): each rule is one link; a request passes the whole chain or stops at the first refusal. */
class BookingChecksTest {
    private final World w = new World();
    private final Event event = w.event("Spring Jazz Night");
    private final Instant now = w.clock.instant();

    private BookingCheck chain(int maxOpen) {
        return new EventOnSaleCheck().then(new SeatCountCheck()).then(new SeatExistsCheck()).then(new OpenHoldsCheck(maxOpen)).then(new SeatFreeCheck());
    }

    private BookingRequest request(List<String> seats, int open) { return new BookingRequest(event, "alice", seats, now, open); }

    private String firstId() { return event.seatMap().iterator().next().id(); }

    @Test void aGoodRequestPassesEveryLink() {
        assertDoesNotThrow(() -> chain(3).check(request(List.of(firstId()), 0)));
    }

    @Test void noSeatsOrDuplicateSeatsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> chain(3).check(request(List.of(), 0)));
        assertThrows(IllegalArgumentException.class, () -> chain(3).check(request(List.of(firstId(), firstId()), 0)));
    }

    @Test void moreSeatsThanTheEventAllowsAreRefused() {
        List<String> ids = new java.util.ArrayList<>();
        for (Seat s : event.seatMap()) { ids.add(s.id()); if (ids.size() == event.maxSeatsPerOrder() + 1) break; }
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> chain(3).check(request(ids, 0)));
        assertTrue(e.getMessage().contains("at most"));
    }

    @Test void unknownSeatsAreNotFound() {
        assertThrows(NotFoundException.class, () -> chain(3).check(request(List.of("nope"), 0)));
    }

    @Test void takenSeatsAreRefused() {
        event.seatMap().iterator().next().hold("OTHER");
        assertThrows(IllegalStateException.class, () -> chain(3).check(request(List.of(firstId()), 0)));
    }

    @Test void tooManyUnpaidBookingsAreRefused() {
        assertThrows(IllegalStateException.class, () -> chain(3).check(request(List.of(firstId()), 3)));
    }

    @Test void cancelledEventsAndClosedSalesAreRefused() {
        BookingRequest late = new BookingRequest(event, "alice", List.of(firstId()), event.saleClosesAt().plusSeconds(1), 0);
        assertThrows(IllegalStateException.class, () -> chain(3).check(late));
        event.cancel();
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> chain(3).check(request(List.of(firstId()), 0)));
        assertTrue(e.getMessage().contains("cancelled"));
    }

    @Test void theFirstRefusalWinsAndLaterLinksAreNotAsked() {
        event.cancel();
        // the seat is also unknown, but the sale check comes first in the chain
        assertThrows(IllegalStateException.class, () -> chain(3).check(request(List.of("nope"), 0)));
    }

    @Test void aNewRuleIsOneNewLink() {
        BookingCheck noFirstSeat = new BookingCheck() {
            @Override protected void verify(BookingRequest r) { if (r.seatIds().contains(firstId())) throw new IllegalStateException("reserved for the organiser"); }
        };
        BookingCheck longer = chain(3).then(noFirstSeat);
        assertThrows(IllegalStateException.class, () -> longer.check(request(List.of(firstId()), 0)));
    }
}
