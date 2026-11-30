package com.eventtix.service;

/** Every chosen seat must be part of the event's seat map. */
public class SeatExistsCheck extends BookingCheck {
    @Override protected void verify(BookingRequest r) {
        for (String id : r.seatIds()) {
            if (r.event().seat(id).isEmpty()) throw new NotFoundException("This event has no seat " + id);
        }
    }
}
