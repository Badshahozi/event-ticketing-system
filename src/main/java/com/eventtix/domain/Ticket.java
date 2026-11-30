package com.eventtix.domain;

import java.io.Serializable;
import java.time.Instant;

/** An e-ticket for one seat. The code is the id; it is shown at the gate and can be used once. */
public final class Ticket implements Entity, Serializable {
    private static final long serialVersionUID = 1L;

    private final String code;
    private final String bookingId;
    private final String eventId;
    private final String seatId;
    private final String owner;
    private final Instant issuedAt;
    private Instant usedAt;
    private boolean voided;

    public Ticket(String code, String bookingId, String eventId, String seatId, String owner, Instant issuedAt) {
        this.code = code;
        this.bookingId = bookingId;
        this.eventId = eventId;
        this.seatId = seatId;
        this.owner = owner;
        this.issuedAt = issuedAt;
    }

    @Override public String id() { return code; }
    public String code() { return code; }
    public String bookingId() { return bookingId; }
    public String eventId() { return eventId; }
    public String seatId() { return seatId; }
    public String owner() { return owner; }
    public Instant issuedAt() { return issuedAt; }
    public Instant usedAt() { return usedAt; }
    public boolean isUsed() { return usedAt != null; }
    public boolean isVoided() { return voided; }

    /** A cancelled booking voids its tickets. */
    public void voidTicket() { voided = true; }

    /** @throws IllegalStateException when the ticket was cancelled or already used */
    public void checkIn(Instant when) {
        if (voided) throw new IllegalStateException("This ticket was cancelled");
        if (usedAt != null) throw new IllegalStateException("This ticket was already used at " + usedAt);
        usedAt = when;
    }
}
