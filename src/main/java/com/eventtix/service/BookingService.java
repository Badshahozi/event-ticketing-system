package com.eventtix.service;

import com.eventtix.domain.Booking;
import com.eventtix.domain.BookingState;
import com.eventtix.domain.Event;
import com.eventtix.domain.EventType;
import com.eventtix.domain.Hold;
import com.eventtix.domain.Repository;
import com.eventtix.domain.Seat;
import com.eventtix.domain.SeatStatus;
import com.eventtix.domain.Ticket;
import com.eventtix.domain.TixEvent;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/**
 * The main use case: hold seats, use a promo code, pay, get tickets, cancel. It uses a chain of checks
 * (Chain of Responsibility), a Memento-based {@link Hold}, a booking State machine, a seat selection Strategy,
 * a payment port (Adapter behind it) and the event publisher (Observer).
 */
public class BookingService implements BookingOperations {
    private final Repository<Event> events;
    private final Repository<Booking> bookings;
    private final TicketService tickets;
    private final PromoService promos;
    private final PaymentPort payments;
    private final SeatSelectionStrategy selection;
    private final BookingCheck checks;
    private final EventPublisher publisher;
    private final Clock clock;
    private final Duration holdFor;

    public BookingService(Repository<Event> events, Repository<Booking> bookings, TicketService tickets, PromoService promos,
                          PaymentPort payments, SeatSelectionStrategy selection, BookingCheck checks,
                          EventPublisher publisher, Clock clock, Duration holdFor) {
        this.events = events;
        this.bookings = bookings;
        this.tickets = tickets;
        this.promos = promos;
        this.payments = payments;
        this.selection = selection;
        this.checks = checks;
        this.publisher = publisher;
        this.clock = clock;
        this.holdFor = holdFor;
    }

    private Event event(String id) {
        return events.findById(id == null ? "" : id).orElseThrow(() -> new NotFoundException("No event " + id));
    }

    @Override public synchronized Booking hold(String customer, String eventId, List<String> seatIds) {
        expireHolds();
        Event event = event(eventId);
        Instant now = clock.instant();
        int open = (int) bookings.findAll().stream()
                .filter(b -> b.customer().equals(customer) && b.state() == BookingState.HELD).count();
        checks.check(new BookingRequest(event, customer, seatIds, now, open));
        String id = Ids.next("BK");
        List<Seat> seats = seatIds.stream().map(s -> event.seat(s).orElseThrow()).toList();
        Hold hold = Hold.place(id, seats, now.plus(holdFor));          // all or nothing (Memento)
        long subtotal = seats.stream().mapToLong(event::priceOf).sum();
        Booking booking = new Booking(id, eventId, customer, seatIds, hold, now, subtotal);
        events.save(event);
        bookings.save(booking);
        publisher.publish(new TixEvent(EventType.BOOKING_HELD, eventId, id, customer, seatIds.size() + " seats", now));
        return booking;
    }

    @Override public synchronized Booking holdBest(String customer, String eventId, int count) {
        expireHolds();
        Event event = event(eventId);
        if (event.maxSeatsPerOrder() < count) throw new IllegalArgumentException("You can book at most " + event.maxSeatsPerOrder() + " seats at once");
        List<String> ids = selection.choose(event, count).stream().map(Seat::id).toList();
        return hold(customer, eventId, ids);
    }

    @Override public synchronized Booking applyPromo(String bookingId, String code) {
        expireHolds();
        Booking booking = get(bookingId);
        if (booking.state() != BookingState.HELD) throw new IllegalStateException("A promo code can only be changed while the seats are held");
        if (code == null || code.isBlank()) {
            booking.setPromo(null, 0);
        } else {
            Event event = event(booking.eventId());
            List<Long> prices = booking.seatIds().stream().map(s -> event.priceOf(event.seat(s).orElseThrow())).toList();
            PromoService.Applied applied = promos.apply(code, event, prices);
            booking.setPromo(applied.promo().code(), applied.discountCents());
        }
        bookings.save(booking);
        return booking;
    }

    @Override public synchronized Booking pay(String bookingId, String cardToken) {
        expireHolds();
        Booking booking = get(bookingId);
        booking.state().pay();                                       // refuses at once when the state does not allow it
        long total = booking.totalCents();
        String reference = "FREE";
        if (total > 0) {
            PaymentResult result = payments.charge(booking.customer(), total, cardToken);
            if (!result.ok()) throw new IllegalStateException("Payment declined: " + result.message());
            reference = result.reference();
        }
        Event event = event(booking.eventId());
        for (String seatId : booking.seatIds()) event.seat(seatId).orElseThrow().sell(booking.id());
        booking.markPaid(reference, clock.instant());
        events.save(event);
        bookings.save(booking);
        if (booking.promoCode() != null) promos.recordUse(booking.promoCode());
        tickets.issue(booking);
        publisher.publish(new TixEvent(EventType.BOOKING_PAID, event.id(), booking.id(), booking.customer(), Money.format(total), clock.instant()));
        if (event.seatMap().count(SeatStatus.AVAILABLE) == 0 && event.seatMap().count(SeatStatus.HELD) == 0) {
            publisher.publish(new TixEvent(EventType.EVENT_SOLD_OUT, event.id(), null, null, "sold out", clock.instant()));
        }
        return booking;
    }

    @Override public synchronized Booking cancel(String bookingId) {
        expireHolds();
        Booking booking = get(bookingId);
        Event event = event(booking.eventId());
        if (booking.state() == BookingState.PAID && !clock.instant().isBefore(event.startsAt())) {
            throw new IllegalStateException("The event has already started, so the booking cannot be cancelled");
        }
        cancelNow(booking, event);
        return booking;
    }

    /** Cancels the booking and, when it was paid, refunds it. Used by a customer and when the whole event is cancelled. */
    private void cancelNow(Booking booking, Event event) {
        boolean wasPaid = booking.state() == BookingState.PAID;
        booking.state().cancel();                                   // refuses when already cancelled or expired
        String detail = "released";
        if (wasPaid && booking.totalCents() > 0) {
            PaymentResult refund = payments.refund(booking.paymentRef(), booking.totalCents());
            if (!refund.ok()) throw new IllegalStateException("The refund failed: " + refund.message());
            detail = "refunded " + Money.format(booking.totalCents());
        } else if (wasPaid) {
            detail = "refunded 0.00";
        }
        booking.markCancelled();
        booking.hold().release(event.seatMap());                    // seats go back exactly as before the booking (Memento)
        if (wasPaid) tickets.voidFor(booking.id());
        events.save(event);
        bookings.save(booking);
        publisher.publish(new TixEvent(EventType.BOOKING_CANCELLED, event.id(), booking.id(), booking.customer(), detail, clock.instant()));
    }

    /** When an event is cancelled, every active booking of it is cancelled and refunded. */
    public synchronized int cancelAllFor(String eventId) {
        int count = 0;
        for (Booking b : forEvent(eventId)) {
            if (!b.state().isActive()) continue;
            cancelNow(b, event(eventId));
            count++;
        }
        return count;
    }

    @Override public synchronized int expireHolds() {
        Instant now = clock.instant();
        int count = 0;
        for (Booking b : bookings.findAll()) {
            if (b.state() != BookingState.HELD || !b.hold().expired(now)) continue;
            Event event = event(b.eventId());
            b.markExpired();
            b.hold().release(event.seatMap());
            events.save(event);
            bookings.save(b);
            publisher.publish(new TixEvent(EventType.BOOKING_EXPIRED, event.id(), b.id(), b.customer(), "hold ran out", now));
            count++;
        }
        return count;
    }

    @Override public synchronized Booking get(String bookingId) {
        return bookings.findById(bookingId == null ? "" : bookingId).orElseThrow(() -> new NotFoundException("No booking " + bookingId));
    }

    @Override public synchronized List<Booking> forCustomer(String customer) {
        expireHolds();
        return bookings.findAll().stream().filter(b -> b.customer().equals(customer))
                .sorted(Comparator.comparing(Booking::createdAt).reversed()).toList();
    }

    @Override public synchronized List<Booking> forEvent(String eventId) {
        expireHolds();
        return bookings.findAll().stream().filter(b -> b.eventId().equals(eventId))
                .sorted(Comparator.comparing(Booking::createdAt)).toList();
    }

    /** Tickets of one booking, for the notification listener. */
    public List<Ticket> ticketsOf(String bookingId) { return tickets.forBooking(bookingId); }
}
