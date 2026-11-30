package com.eventtix.service;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.World;
import com.eventtix.domain.Event;
import com.eventtix.domain.Seat;
import com.eventtix.domain.SeatStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Strategy (L8): "best available" and "cheapest" are two interchangeable ways to pick seats. */
class SeatSelectionStrategyTest {
    @Test void bestAvailablePicksNeighboursNearTheMiddleOfTheFirstRowThatFits() {
        Event e = new World().event("Hamlet");
        List<Seat> seats = new BestAvailableStrategy().choose(e, 2);
        assertEquals(2, seats.size());
        String row = seats.get(0).id().substring(0, seats.get(0).id().lastIndexOf('-'));
        assertTrue(seats.get(1).id().startsWith(row), "both seats are in the same row");
        assertEquals(1, Math.abs(num(seats.get(0)) - num(seats.get(1))), "side by side");
    }

    @Test void bestAvailableSkipsTakenSeatsAndStillFindsNeighbours() {
        Event e = new World().event("Spring Jazz Night");
        List<Seat> first = new BestAvailableStrategy().choose(e, 2);
        first.get(0).hold("X");
        List<Seat> second = new BestAvailableStrategy().choose(e, 2);
        for (Seat s : second) assertEquals(SeatStatus.AVAILABLE, s.status());
        assertEquals(1, Math.abs(num(second.get(0)) - num(second.get(1))));
    }

    @Test void bestAvailableFallsBackToSeparateSeatsWhenNoBlockIsFree() {
        Event e = new World().event("Spring Jazz Night");
        // leave only every other seat free
        int i = 0;
        for (Seat s : e.seatMap()) if (i++ % 2 == 0) s.hold("X");
        List<Seat> picked = new BestAvailableStrategy().choose(e, 3);
        assertEquals(3, picked.size());
    }

    @Test void bestAvailableSaysWhenThereAreNotEnoughSeats() {
        Event e = new World().event("Spring Jazz Night");
        assertThrows(IllegalStateException.class, () -> new BestAvailableStrategy().choose(e, 41));
        assertThrows(IllegalArgumentException.class, () -> new BestAvailableStrategy().choose(e, 0));
    }

    @Test void cheapestPicksTheLowestPricesFirst() {
        Event e = new World().event("Hamlet");   // the theatre has VIP seats that cost double
        List<Seat> picked = new CheapestSeatsStrategy().choose(e, 5);
        for (Seat s : picked) assertEquals(e.basePriceCents(), e.priceOf(s));
    }

    @Test void cheapestFailsWhenTooFewSeatsAreLeft() {
        Event e = new World().event("Spring Jazz Night");
        assertThrows(IllegalStateException.class, () -> new CheapestSeatsStrategy().choose(e, 41));
    }

    private static int num(Seat s) { return Integer.parseInt(s.id().substring(s.id().lastIndexOf('-') + 1)); }
}
