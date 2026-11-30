package com.eventtix.domain;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Caretaker of the Memento pattern (L13). Placing a hold takes a snapshot of every seat first, holds the seats
 * one by one, and if one of them is not free it rolls the others back from their snapshots, so a hold is all or
 * nothing. Releasing later restores the seats to exactly what they were before the booking started.
 */
public final class Hold implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Instant expiresAt;
    private final Map<String, Seat.Memento> before;

    private Hold(Instant expiresAt, Map<String, Seat.Memento> before) {
        this.expiresAt = expiresAt;
        this.before = before;
    }

    /** @throws IllegalStateException when any seat is not available; then no seat is changed */
    public static Hold place(String bookingId, List<Seat> seats, Instant expiresAt) {
        Map<String, Seat.Memento> snapshots = new LinkedHashMap<>();
        List<Seat> done = new ArrayList<>();
        try {
            for (Seat seat : seats) {
                snapshots.put(seat.id(), seat.save());
                seat.hold(bookingId);
                done.add(seat);
            }
        } catch (IllegalStateException e) {
            for (Seat seat : done) seat.restore(snapshots.get(seat.id()));
            throw e;
        }
        return new Hold(expiresAt, snapshots);
    }

    public Instant expiresAt() { return expiresAt; }

    public boolean expired(Instant now) { return !expiresAt.isAfter(now); }

    /** Puts every seat of this hold back to how it was before the hold. */
    public void release(SeatMapNode map) {
        for (Map.Entry<String, Seat.Memento> e : before.entrySet()) {
            map.findSeat(e.getKey()).ifPresent(seat -> seat.restore(e.getValue()));
        }
    }
}
