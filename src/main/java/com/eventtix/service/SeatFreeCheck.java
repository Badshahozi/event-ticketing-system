package com.eventtix.service;

import com.eventtix.domain.Seat;
import com.eventtix.domain.SeatStatus;

/** Every chosen seat must be free right now. */
public class SeatFreeCheck extends BookingCheck {
    @Override protected void verify(BookingRequest r) {
        for (String id : r.seatIds()) {
            Seat seat = r.event().seat(id).orElseThrow();
            if (seat.status() != SeatStatus.AVAILABLE) throw new IllegalStateException("Seat " + seat.name() + " is not available");
        }
    }
}
