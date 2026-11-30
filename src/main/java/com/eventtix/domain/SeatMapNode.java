package com.eventtix.domain;

import java.io.Serializable;
import java.util.Optional;

/**
 * Composite pattern (L10): the component that a single {@link Seat} (leaf) and a {@link SeatGroup}
 * (venue, section or row) have in common. Callers ask a node "how many seats are free?" and never
 * care whether it is one seat or a whole hall. Iterating a node visits every seat below it
 * (Iterator pattern, see {@link SeatIterator}).
 */
public interface SeatMapNode extends Iterable<Seat>, Serializable {
    String id();
    String name();
    int totalSeats();
    int count(SeatStatus status);
    Optional<Seat> findSeat(String seatId);
}
