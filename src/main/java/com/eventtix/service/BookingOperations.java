package com.eventtix.service;

import com.eventtix.domain.Booking;

import java.util.List;

/** What a user interface may do with bookings. The real service and its protection proxy both implement it. */
public interface BookingOperations {
    Booking hold(String customer, String eventId, List<String> seatIds);
    Booking holdBest(String customer, String eventId, int count);
    Booking applyPromo(String bookingId, String code);
    Booking pay(String bookingId, String cardToken);
    Booking cancel(String bookingId);
    Booking get(String bookingId);
    List<Booking> forCustomer(String customer);
    List<Booking> forEvent(String eventId);
    /** Releases the seats of every hold that ran out of time. Returns how many holds were released. */
    int expireHolds();
}
