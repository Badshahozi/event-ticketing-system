package com.eventtix.service;

import java.util.Comparator;
import java.util.List;

/** "Buy 3, get 1 free": in every complete group of n+1 seats the cheapest one is free. */
public class BuyNGetOneFreeDiscount implements DiscountStrategy {
    private final int n;

    public BuyNGetOneFreeDiscount(int n) {
        if (n < 1 || n > 9) throw new IllegalArgumentException("Buy N get one free needs N between 1 and 9");
        this.n = n;
    }

    @Override public long discountCents(List<Long> seatPrices) {
        List<Long> sorted = seatPrices.stream().sorted(Comparator.reverseOrder()).toList();
        long discount = 0;
        for (int i = 0; i < sorted.size(); i++) {
            if ((i + 1) % (n + 1) == 0) discount += sorted.get(i);
        }
        return discount;
    }
}
