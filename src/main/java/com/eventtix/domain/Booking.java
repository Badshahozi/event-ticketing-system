package com.eventtix.domain;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;

/** One customer's order for seats of one event. It moves through {@link BookingState}. */
public final class Booking implements Entity, Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String eventId;
    private final String customer;
    private final List<String> seatIds;
    private final Hold hold;
    private final Instant createdAt;
    private final long subtotalCents;
    private BookingState state = BookingState.HELD;
    private String promoCode;
    private long discountCents;
    private String paymentRef;
    private Instant paidAt;

    public Booking(String id, String eventId, String customer, List<String> seatIds, Hold hold, Instant createdAt, long subtotalCents) {
        this.id = id;
        this.eventId = eventId;
        this.customer = customer;
        this.seatIds = List.copyOf(seatIds);
        this.hold = hold;
        this.createdAt = createdAt;
        this.subtotalCents = subtotalCents;
    }

    @Override public String id() { return id; }
    public String eventId() { return eventId; }
    public String customer() { return customer; }
    public List<String> seatIds() { return seatIds; }
    public Hold hold() { return hold; }
    public Instant createdAt() { return createdAt; }
    public BookingState state() { return state; }
    public long subtotalCents() { return subtotalCents; }
    public long discountCents() { return discountCents; }
    public long totalCents() { return subtotalCents - discountCents; }
    public String promoCode() { return promoCode; }
    public String paymentRef() { return paymentRef; }
    public Instant paidAt() { return paidAt; }

    /** Only a booking that is still HELD can take or lose a promo code. */
    public void setPromo(String code, long discount) {
        if (state != BookingState.HELD) throw new IllegalStateException("A promo code can only be changed while the seats are held");
        if (discount < 0 || discount > subtotalCents) throw new IllegalArgumentException("Invalid discount");
        this.promoCode = code;
        this.discountCents = discount;
    }

    public void markPaid(String reference, Instant when) {
        state = state.pay();
        this.paymentRef = reference;
        this.paidAt = when;
    }

    public void markCancelled() { state = state.cancel(); }

    public void markExpired() { state = state.expire(); }
}
