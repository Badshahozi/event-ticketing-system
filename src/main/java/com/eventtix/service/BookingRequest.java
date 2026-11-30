package com.eventtix.service;

import com.eventtix.domain.Event;

import java.time.Instant;
import java.util.List;

/** What the chain of checks looks at: the event, who asks, which seats, and how many unpaid holds they have already. */
public record BookingRequest(Event event, String customer, List<String> seatIds, Instant now, int openHolds) { }
