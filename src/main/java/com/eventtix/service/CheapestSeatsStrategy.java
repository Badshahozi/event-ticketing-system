package com.eventtix.service;

import com.eventtix.domain.Event;
import com.eventtix.domain.Seat;
import com.eventtix.domain.SeatStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The cheapest free seats, in seat-map order when prices are equal. They need not be together. */
public class CheapestSeatsStrategy implements SeatSelectionStrategy {
    @Override public List<Seat> choose(Event event, int count) {
        if (count < 1) throw new IllegalArgumentException("Choose at least one seat");
        List<Seat> free = new ArrayList<>();
        for (Seat s : event.seatMap()) if (s.status() == SeatStatus.AVAILABLE) free.add(s);
        if (free.size() < count) throw new IllegalStateException("Only " + free.size() + " seats are left");
        free.sort(Comparator.comparingLong(event::priceOf));   // stable sort keeps the map order for equal prices
        return new ArrayList<>(free.subList(0, count));
    }
}
