package com.eventtix.domain;

import java.io.Serializable;
import java.time.Instant;

/**
 * A promo code. {@code kind} and {@code value} say what it does (for example PERCENT 10); the Strategy that
 * calculates the discount is chosen by the service from the kind. The code is the id, always upper case.
 */
public final class PromoCode implements Entity, Serializable {
    private static final long serialVersionUID = 1L;

    private final String code;
    private final String kind;
    private final long value;
    private final Instant validFrom;
    private final Instant validUntil;
    private final int maxUses;          // 0 = unlimited
    private final String eventId;       // null = valid for every event
    private int usedCount;

    public PromoCode(String code, String kind, long value, Instant validFrom, Instant validUntil, int maxUses, String eventId) {
        if (code == null || !code.matches("[A-Za-z0-9_-]{3,20}")) throw new IllegalArgumentException("A promo code has 3-20 letters, digits, dashes or underscores");
        if (kind == null || kind.isBlank()) throw new IllegalArgumentException("A promo code needs a kind");
        if (value <= 0) throw new IllegalArgumentException("The value of a promo code must be more than 0");
        if (maxUses < 0) throw new IllegalArgumentException("Maximum uses cannot be negative");
        if (validFrom != null && validUntil != null && validUntil.isBefore(validFrom)) throw new IllegalArgumentException("The promo code ends before it starts");
        this.code = code.toUpperCase();
        this.kind = kind.toUpperCase();
        this.value = value;
        this.validFrom = validFrom;
        this.validUntil = validUntil;
        this.maxUses = maxUses;
        this.eventId = eventId == null || eventId.isBlank() ? null : eventId;
    }

    @Override public String id() { return code; }
    public String code() { return code; }
    public String kind() { return kind; }
    public long value() { return value; }
    public Instant validFrom() { return validFrom; }
    public Instant validUntil() { return validUntil; }
    public int maxUses() { return maxUses; }
    public String eventId() { return eventId; }
    public int usedCount() { return usedCount; }

    public boolean startedAt(Instant now) { return validFrom == null || !now.isBefore(validFrom); }
    public boolean endedAt(Instant now) { return validUntil != null && now.isAfter(validUntil); }
    public boolean usedUp() { return maxUses > 0 && usedCount >= maxUses; }

    public void recordUse() { usedCount++; }
}
