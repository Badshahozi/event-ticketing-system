package com.eventtix.domain;

import java.io.Serializable;
import java.time.Instant;
import java.util.Optional;

/**
 * A concert, match or show with a seat map. Built with the Builder pattern (L9): it has five required and
 * four optional fields, and the builder checks them together before the Event exists.
 */
public final class Event implements Entity, Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String name;
    private final String venue;
    private final String description;
    private final Instant startsAt;
    private final Instant saleOpensAt;
    private final Instant saleClosesAt;
    private final long basePriceCents;
    private final int maxSeatsPerOrder;
    private final SeatGroup seatMap;
    private boolean cancelled;

    private Event(Builder b) {
        this.id = b.id;
        this.name = b.name;
        this.venue = b.venue;
        this.description = b.description;
        this.startsAt = b.startsAt;
        this.saleOpensAt = b.saleOpensAt;
        this.saleClosesAt = b.saleClosesAt == null ? b.startsAt : b.saleClosesAt;
        this.basePriceCents = b.basePriceCents;
        this.maxSeatsPerOrder = b.maxSeatsPerOrder;
        this.seatMap = b.seatMap;
    }

    @Override public String id() { return id; }
    public String name() { return name; }
    public String venue() { return venue; }
    public String description() { return description; }
    public Instant startsAt() { return startsAt; }
    public Instant saleOpensAt() { return saleOpensAt; }
    public Instant saleClosesAt() { return saleClosesAt; }
    public long basePriceCents() { return basePriceCents; }
    public int maxSeatsPerOrder() { return maxSeatsPerOrder; }
    public SeatGroup seatMap() { return seatMap; }
    public boolean isCancelled() { return cancelled; }

    public void cancel() { cancelled = true; }

    public Optional<Seat> seat(String seatId) { return seatMap.findSeat(seatId); }

    public long priceOf(Seat seat) { return basePriceCents * seat.category().percent() / 100; }

    public boolean isOnSale(Instant now) {
        return !cancelled && !now.isBefore(saleOpensAt) && now.isBefore(saleClosesAt) && now.isBefore(startsAt);
    }

    public static Builder builder(String id) { return new Builder(id); }

    public static final class Builder {
        private final String id;
        private String name;
        private String venue;
        private String description = "";
        private Instant startsAt;
        private Instant saleOpensAt = Instant.EPOCH;
        private Instant saleClosesAt;
        private long basePriceCents = -1;
        private int maxSeatsPerOrder = 6;
        private SeatGroup seatMap;

        private Builder(String id) { this.id = id; }

        public Builder name(String v) { this.name = v; return this; }
        public Builder venue(String v) { this.venue = v; return this; }
        public Builder description(String v) { this.description = v == null ? "" : v; return this; }
        public Builder startsAt(Instant v) { this.startsAt = v; return this; }
        public Builder saleOpensAt(Instant v) { this.saleOpensAt = v == null ? Instant.EPOCH : v; return this; }
        public Builder saleClosesAt(Instant v) { this.saleClosesAt = v; return this; }
        public Builder basePriceCents(long v) { this.basePriceCents = v; return this; }
        public Builder maxSeatsPerOrder(int v) { this.maxSeatsPerOrder = v; return this; }
        public Builder seatMap(SeatGroup v) { this.seatMap = v; return this; }

        public Event build() {
            if (id == null || id.isBlank()) throw new IllegalArgumentException("An event needs an id");
            if (name == null || name.isBlank() || name.length() > 100) throw new IllegalArgumentException("Event name is required (100 characters at most)");
            if (venue == null || venue.isBlank() || venue.length() > 100) throw new IllegalArgumentException("Venue is required (100 characters at most)");
            if (startsAt == null) throw new IllegalArgumentException("The start time is required");
            if (basePriceCents < 0) throw new IllegalArgumentException("The base price is required and cannot be negative");
            if (seatMap == null || seatMap.totalSeats() == 0) throw new IllegalArgumentException("An event needs a seat map with seats");
            if (maxSeatsPerOrder < 1 || maxSeatsPerOrder > 10) throw new IllegalArgumentException("Seats per order must be between 1 and 10");
            Instant closes = saleClosesAt == null ? startsAt : saleClosesAt;
            if (closes.isAfter(startsAt)) throw new IllegalArgumentException("Sales must close before the event starts");
            if (closes.isBefore(saleOpensAt)) throw new IllegalArgumentException("Sales cannot close before they open");
            return new Event(this);
        }
    }
}
