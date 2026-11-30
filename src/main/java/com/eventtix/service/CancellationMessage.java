package com.eventtix.service;

import com.eventtix.domain.Booking;
import com.eventtix.domain.Event;

/** "Your booking was cancelled" with the refund, if there was one. */
public class CancellationMessage extends TicketMessage {
    private final Event event;
    private final Booking booking;
    private final String reason;

    public CancellationMessage(DeliveryChannel channel, Event event, Booking booking, String reason) {
        super(channel);
        this.event = event;
        this.booking = booking;
        this.reason = reason;
    }

    @Override public String subject() { return "Booking " + booking.id() + " cancelled"; }

    @Override public String body() {
        return "Your booking " + booking.id() + " for " + event.name() + " was cancelled.\n" + reason
                + "\nRefund: " + Money.format(booking.totalCents()) + " (payment " + booking.paymentRef() + ")";
    }
}
