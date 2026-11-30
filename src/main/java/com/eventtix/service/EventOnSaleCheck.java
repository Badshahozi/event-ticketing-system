package com.eventtix.service;

/** The event must not be cancelled and sales must be open. */
public class EventOnSaleCheck extends BookingCheck {
    @Override protected void verify(BookingRequest r) {
        if (r.event().isCancelled()) throw new IllegalStateException("This event was cancelled");
        if (!r.event().isOnSale(r.now())) throw new IllegalStateException("Ticket sales for this event are not open");
    }
}
