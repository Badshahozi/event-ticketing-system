package com.eventtix.service;

import com.eventtix.domain.Event;
import com.eventtix.domain.Seat;

import java.util.List;

/** Strategy (L8): "give me N seats" can mean the best seats together, or simply the cheapest. */
public interface SeatSelectionStrategy {
    /** @return exactly {@code count} available seats
     *  @throws IllegalStateException when the event does not have that many free seats */
    List<Seat> choose(Event event, int count);
}
