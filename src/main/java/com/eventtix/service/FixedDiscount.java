package com.eventtix.service;

import java.util.List;

/** A fixed amount off the whole order, but never below zero. */
public class FixedDiscount implements DiscountStrategy {
    private final long cents;

    public FixedDiscount(long cents) {
        if (cents < 1) throw new IllegalArgumentException("A fixed discount must be at least 1 cent");
        this.cents = cents;
    }

    @Override public long discountCents(List<Long> seatPrices) {
        long sum = seatPrices.stream().mapToLong(Long::longValue).sum();
        return Math.min(cents, sum);
    }
}
