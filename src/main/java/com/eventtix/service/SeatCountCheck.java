package com.eventtix.service;

import java.util.HashSet;

/** At least one seat, no seat twice, and no more than the event allows per order. */
public class SeatCountCheck extends BookingCheck {
    @Override protected void verify(BookingRequest r) {
        if (r.seatIds() == null || r.seatIds().isEmpty()) throw new IllegalArgumentException("Choose at least one seat");
        if (new HashSet<>(r.seatIds()).size() != r.seatIds().size()) throw new IllegalArgumentException("The same seat was chosen twice");
        int max = r.event().maxSeatsPerOrder();
        if (r.seatIds().size() > max) throw new IllegalArgumentException("You can book at most " + max + " seats at once");
    }
}
