package com.eventtix.domain;

import java.io.Serializable;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * Leaf of the seat map (Composite) and the originator of the Memento pattern: {@link #save()} captures
 * the state and {@link #restore(Memento)} brings back exactly that state without anybody else seeing the fields.
 */
public final class Seat implements SeatMapNode {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String name;
    private final SeatCategory category;
    private SeatStatus status = SeatStatus.AVAILABLE;
    private String holder;   // id of the booking that holds or bought the seat

    public Seat(String id, String name, SeatCategory category) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("A seat needs an id");
        this.id = id;
        this.name = name;
        this.category = category == null ? SeatCategory.STANDARD : category;
    }

    @Override public String id() { return id; }
    @Override public String name() { return name; }
    public SeatCategory category() { return category; }
    public SeatStatus status() { return status; }
    public String holder() { return holder; }
    @Override public int totalSeats() { return 1; }
    @Override public int count(SeatStatus s) { return status == s ? 1 : 0; }
    @Override public Optional<Seat> findSeat(String seatId) { return id.equals(seatId) ? Optional.of(this) : Optional.empty(); }

    @Override public Iterator<Seat> iterator() {
        return new Iterator<>() {
            private boolean done;
            @Override public boolean hasNext() { return !done; }
            @Override public Seat next() {
                if (done) throw new NoSuchElementException();
                done = true;
                return Seat.this;
            }
        };
    }

    /** AVAILABLE -> HELD for one booking. */
    public void hold(String bookingId) {
        if (status != SeatStatus.AVAILABLE) throw new IllegalStateException("Seat " + name + " is not available");
        status = SeatStatus.HELD;
        holder = bookingId;
    }

    /** HELD -> SOLD, only for the booking that holds the seat. */
    public void sell(String bookingId) {
        if (status != SeatStatus.HELD || !bookingId.equals(holder)) throw new IllegalStateException("Seat " + name + " is not held by this booking");
        status = SeatStatus.SOLD;
    }

    /** Memento: an opaque snapshot of the seat's state. */
    public static final class Memento implements Serializable {
        private static final long serialVersionUID = 1L;
        private final SeatStatus status;
        private final String holder;

        private Memento(SeatStatus status, String holder) { this.status = status; this.holder = holder; }
    }

    public Memento save() { return new Memento(status, holder); }

    public void restore(Memento m) {
        this.status = m.status;
        this.holder = m.holder;
    }

    @Override public String toString() { return name + " " + status; }
}
