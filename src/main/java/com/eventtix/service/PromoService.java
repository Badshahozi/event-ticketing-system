package com.eventtix.service;

import com.eventtix.domain.Event;
import com.eventtix.domain.PromoCode;
import com.eventtix.domain.Repository;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Creates promo codes and turns a code plus an order into a discount through the Strategy of its kind. */
public class PromoService implements PromoOperations {
    /** The result of using a code on an order. */
    public record Applied(PromoCode promo, long discountCents) { }

    private final Repository<PromoCode> promos;
    private final Map<String, DiscountFactory> kinds;
    private final Repository<Event> events;
    private final Clock clock;

    public PromoService(Repository<PromoCode> promos, Repository<Event> events, Map<String, DiscountFactory> kinds, Clock clock) {
        this.promos = promos;
        this.events = events;
        this.kinds = Map.copyOf(kinds);
        this.clock = clock;
    }

    @Override public synchronized PromoCode create(String code, String kind, long value, Instant validFrom, Instant validUntil, int maxUses, String eventId) {
        String k = kind == null ? "" : kind.trim().toUpperCase();
        DiscountFactory factory = kinds.get(k);
        if (factory == null) throw new IllegalArgumentException("Unknown promo kind " + kind + ". Choose one of " + kinds());
        PromoCode promo = new PromoCode(code, k, value, validFrom, validUntil, maxUses, eventId);
        factory.create(value);   // rejects bad values (for example 150 percent) before anything is stored
        if (promo.eventId() != null && events.findById(promo.eventId()).isEmpty()) throw new NotFoundException("No event " + promo.eventId());
        if (promos.findById(promo.code()).isPresent()) throw new IllegalStateException("The promo code " + promo.code() + " already exists");
        promos.save(promo);
        return promo;
    }

    @Override public synchronized List<PromoCode> list() {
        return promos.findAll().stream().sorted(Comparator.comparing(PromoCode::code)).toList();
    }

    @Override public List<String> kinds() { return List.copyOf(new TreeSet<>(kinds.keySet())); }

    /**
     * Checks that the code may be used for this event now and calculates the discount.
     * @throws IllegalArgumentException with the reason when it may not be used
     */
    public synchronized Applied apply(String code, Event event, List<Long> seatPrices) {
        PromoCode promo = promos.findById(code == null ? "" : code.trim().toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Unknown promo code"));
        Instant now = clock.instant();
        if (!promo.startedAt(now)) throw new IllegalArgumentException("This promo code is not valid yet");
        if (promo.endedAt(now)) throw new IllegalArgumentException("This promo code has expired");
        if (promo.usedUp()) throw new IllegalArgumentException("This promo code was used up");
        if (promo.eventId() != null && !promo.eventId().equals(event.id())) throw new IllegalArgumentException("This promo code is not valid for this event");
        long discount = kinds.get(promo.kind()).create(promo.value()).discountCents(seatPrices);
        return new Applied(promo, discount);
    }

    /** Counts one use after the booking was paid. */
    public synchronized void recordUse(String code) {
        promos.findById(code).ifPresent(p -> { p.recordUse(); promos.save(p); });
    }
}
