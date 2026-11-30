package com.eventtix.service;

import com.eventtix.domain.EventType;
import com.eventtix.domain.TixEvent;
import com.eventtix.domain.TixEventListener;

/** Observer (L5): when an event is cancelled, all its bookings are cancelled and refunded. */
public class CancelEventBookingsListener implements TixEventListener {
    private final BookingService bookings;

    public CancelEventBookingsListener(BookingService bookings) { this.bookings = bookings; }

    @Override public void on(TixEvent e) {
        if (e.type() == EventType.EVENT_CANCELLED) bookings.cancelAllFor(e.eventId());
    }
}
