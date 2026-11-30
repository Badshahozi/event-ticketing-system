package com.eventtix.service;

/** One customer cannot block the hall: only a few unpaid holds at the same time. */
public class OpenHoldsCheck extends BookingCheck {
    private final int max;

    public OpenHoldsCheck(int max) { this.max = max; }

    @Override protected void verify(BookingRequest r) {
        if (r.openHolds() >= max) throw new IllegalStateException("You already have " + max + " unpaid bookings. Pay or cancel one first.");
    }
}
