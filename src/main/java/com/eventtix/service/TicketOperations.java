package com.eventtix.service;

import com.eventtix.domain.Ticket;

import java.util.List;

/** What a user interface may do with tickets. The real service and its protection proxy both implement it. */
public interface TicketOperations {
    List<Ticket> mine(String owner);
    List<Ticket> forEvent(String eventId);
    Ticket verify(String code);
    Ticket checkIn(String code);
}
