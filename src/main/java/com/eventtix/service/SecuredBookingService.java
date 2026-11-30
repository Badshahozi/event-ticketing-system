package com.eventtix.service;

import com.eventtix.domain.Booking;
import com.eventtix.domain.Role;

import java.util.List;

/**
 * Protection Proxy (L11): the rules about who may touch which booking live here, so {@link BookingService} stays
 * about booking. Customers act only on their own bookings; staff and the organiser may look at all of them.
 */
public class SecuredBookingService implements BookingOperations {
    private final BookingOperations real;
    private final SessionContext session;

    public SecuredBookingService(BookingOperations real, SessionContext session) {
        this.real = real;
        this.session = session;
    }

    private boolean privileged() { return session.role() == Role.STAFF || session.role() == Role.ADMIN; }

    private Booking own(String bookingId) {
        Booking b = real.get(bookingId);
        if (!b.customer().equals(session.username())) throw new AccessDeniedException("This booking belongs to another customer");
        return b;
    }

    private void onlyMe(String customer) {
        if (!customer.equals(session.username())) throw new AccessDeniedException("You can only book for yourself");
    }

    @Override public Booking hold(String customer, String eventId, List<String> seatIds) { onlyMe(customer); return real.hold(customer, eventId, seatIds); }
    @Override public Booking holdBest(String customer, String eventId, int count) { onlyMe(customer); return real.holdBest(customer, eventId, count); }
    @Override public Booking applyPromo(String bookingId, String code) { own(bookingId); return real.applyPromo(bookingId, code); }
    @Override public Booking pay(String bookingId, String cardToken) { own(bookingId); return real.pay(bookingId, cardToken); }

    @Override public Booking cancel(String bookingId) {
        Booking b = real.get(bookingId);
        if (!b.customer().equals(session.username()) && session.role() != Role.ADMIN) throw new AccessDeniedException("This booking belongs to another customer");
        return real.cancel(bookingId);
    }

    @Override public Booking get(String bookingId) {
        Booking b = real.get(bookingId);
        if (!b.customer().equals(session.username()) && !privileged()) throw new AccessDeniedException("This booking belongs to another customer");
        return b;
    }

    @Override public List<Booking> forCustomer(String customer) {
        if (!customer.equals(session.username()) && !privileged()) throw new AccessDeniedException("You can only see your own bookings");
        return real.forCustomer(customer);
    }

    @Override public List<Booking> forEvent(String eventId) {
        if (!privileged()) throw new AccessDeniedException("Only staff or an administrator can see all bookings of an event");
        return real.forEvent(eventId);
    }

    @Override public int expireHolds() { return real.expireHolds(); }
}
