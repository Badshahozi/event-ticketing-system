package com.eventtix.domain;

import java.time.Instant;

/** A fact that happened, published to the listeners (Observer pattern, L5). */
public record TixEvent(EventType type, String eventId, String bookingId, String customer, String detail, Instant at) { }
