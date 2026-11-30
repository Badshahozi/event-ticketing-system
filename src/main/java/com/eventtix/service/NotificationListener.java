package com.eventtix.service;

import com.eventtix.domain.Booking;
import com.eventtix.domain.Event;
import com.eventtix.domain.Repository;
import com.eventtix.domain.TixEvent;
import com.eventtix.domain.TixEventListener;

/**
 * Observer (L5) that sends messages through a Bridge (L11): when a booking is paid the customer gets the e-tickets,
 * when a paid booking is cancelled the customer gets a note, and when an event sells out the organiser is told.
 * The service that books seats knows nothing about this class.
 */
public class NotificationListener implements TixEventListener {
    private final DeliveryChannel channel;
    private final Repository<Event> events;
    private final Repository<Booking> bookings;
    private final TicketService tickets;
    private final String organiser;

    public NotificationListener(DeliveryChannel channel, Repository<Event> events, Repository<Booking> bookings, TicketService tickets, String organiser) {
        this.channel = channel;
        this.events = events;
        this.bookings = bookings;
        this.tickets = tickets;
        this.organiser = organiser;
    }

    @Override public void on(TixEvent e) {
        switch (e.type()) {
            case BOOKING_PAID -> {
                Booking b = bookings.findById(e.bookingId()).orElseThrow();
                Event event = events.findById(b.eventId()).orElseThrow();
                new ETicketMessage(channel, event, b, tickets.forBooking(b.id())).sendTo(b.customer());
            }
            case BOOKING_CANCELLED -> {
                if (!e.detail().startsWith("refunded")) return;      // an unpaid hold that was released needs no letter
                Booking b = bookings.findById(e.bookingId()).orElseThrow();
                Event event = events.findById(b.eventId()).orElseThrow();
                String why = event.isCancelled() ? "The event was cancelled." : "You cancelled it.";
                new CancellationMessage(channel, event, b, why).sendTo(b.customer());
            }
            case EVENT_SOLD_OUT -> {
                Event event = events.findById(e.eventId()).orElseThrow();
                new OrganizerNoticeMessage(channel, event, "All seats are sold").sendTo(organiser);
            }
            default -> { }
        }
    }
}
