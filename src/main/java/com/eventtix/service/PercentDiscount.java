package com.eventtix.service;

import java.util.List;

/** For example 10 means "10% off the whole order". */
public class PercentDiscount implements DiscountStrategy {
    private final int percent;

    public PercentDiscount(int percent) {
        if (percent < 1 || percent > 100) throw new IllegalArgumentException("A percent discount is between 1 and 100");
        this.percent = percent;
    }

    @Override public long discountCents(List<Long> seatPrices) {
        long sum = seatPrices.stream().mapToLong(Long::longValue).sum();
        return sum * percent / 100;
    }
}
