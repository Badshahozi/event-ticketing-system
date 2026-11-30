package com.eventtix.service;

import com.eventtix.domain.Booking;
import com.eventtix.domain.EventType;
import com.eventtix.domain.Repository;
import com.eventtix.domain.Ticket;
import com.eventtix.domain.TixEvent;

import java.security.SecureRandom;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Issues e-tickets for paid bookings, voids them on cancellation and checks them at the gate. */
public class TicketService implements TicketOperations {
    private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";   // no 0/O, 1/I/L
    private static final int CODE_LENGTH = 10;

    private final Repository<Ticket> tickets;
    private final EventPublisher publisher;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public TicketService(Repository<Ticket> tickets, EventPublisher publisher, Clock clock) {
        this.tickets = tickets;
        this.publisher = publisher;
        this.clock = clock;
    }

    /** One ticket per seat of the booking. Codes are random, so nobody can guess another customer's code. */
    public synchronized List<Ticket> issue(Booking booking) {
        List<Ticket> issued = new ArrayList<>();
        for (String seatId : booking.seatIds()) {
            Ticket t = new Ticket(newCode(), booking.id(), booking.eventId(), seatId, booking.customer(), clock.instant());
            tickets.save(t);
            issued.add(t);
        }
        return issued;
    }

    private String newCode() {
        while (true) {
            StringBuilder sb = new StringBuilder("TKT-");
            for (int i = 0; i < CODE_LENGTH; i++) sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            if (tickets.findById(sb.toString()).isEmpty()) return sb.toString();
        }
    }

    public synchronized List<Ticket> forBooking(String bookingId) {
        return tickets.findAll().stream().filter(t -> t.bookingId().equals(bookingId))
                .sorted(Comparator.comparing(Ticket::seatId)).toList();
    }

    /** A cancelled booking cannot be used at the gate any more. */
    public synchronized void voidFor(String bookingId) {
        for (Ticket t : forBooking(bookingId)) {
            t.voidTicket();
            tickets.save(t);
        }
    }

    @Override public synchronized List<Ticket> mine(String owner) {
        return tickets.findAll().stream().filter(t -> t.owner().equals(owner))
                .sorted(Comparator.comparing(Ticket::issuedAt).thenComparing(Ticket::seatId)).toList();
    }

    @Override public synchronized List<Ticket> forEvent(String eventId) {
        return tickets.findAll().stream().filter(t -> t.eventId().equals(eventId))
                .sorted(Comparator.comparing(Ticket::seatId)).toList();
    }

    @Override public synchronized Ticket verify(String code) {
        return tickets.findById(code == null ? "" : code.trim().toUpperCase())
                .orElseThrow(() -> new NotFoundException("No ticket with this code"));
    }

    @Override public synchronized Ticket checkIn(String code) {
        Ticket t = verify(code);
        t.checkIn(clock.instant());
        tickets.save(t);
        publisher.publish(new TixEvent(EventType.TICKET_CHECKED_IN, t.eventId(), t.bookingId(), t.owner(), t.code(), clock.instant()));
        return t;
    }
}
