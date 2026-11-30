package com.eventtix.service;

import com.eventtix.domain.Booking;
import com.eventtix.domain.Event;
import com.eventtix.domain.Ticket;

import java.util.List;

/** "Here are your tickets": one line per seat with its gate code. */
public class ETicketMessage extends TicketMessage {
    private final Event event;
    private final Booking booking;
    private final List<Ticket> tickets;

    public ETicketMessage(DeliveryChannel channel, Event event, Booking booking, List<Ticket> tickets) {
        super(channel);
        this.event = event;
        this.booking = booking;
        this.tickets = tickets;
    }

    @Override public String subject() { return "Your tickets for " + event.name(); }

    @Override public String body() {
        StringBuilder sb = new StringBuilder();
        sb.append("Thank you for your order ").append(booking.id()).append(".\n");
        sb.append(event.name()).append(" at ").append(event.venue()).append(", ").append(event.startsAt()).append("\n\n");
        for (Ticket t : tickets) {
            String seat = event.seat(t.seatId()).map(s -> s.name()).orElse(t.seatId());
            sb.append("  Seat ").append(seat).append("   code ").append(t.code()).append("\n");
        }
        sb.append("\nTotal paid: ").append(Money.format(booking.totalCents()));
        if (booking.promoCode() != null) sb.append(" (promo ").append(booking.promoCode()).append(")");
        sb.append("\nShow the code at the gate. Each code works once.");
        return sb.toString();
    }
}
