package com.eventtix.service;

import java.util.List;

/**
 * Strategy pattern (L8): one rule for "how much cheaper is this order". Adding a new kind of promo code means
 * a new class and one line in the composition root; the booking code does not change (Open/Closed, L2).
 */
public interface DiscountStrategy {
    /** @param seatPrices the price in cents of every seat in the order
     *  @return the discount in cents, never more than the sum of the prices */
    long discountCents(List<Long> seatPrices);
}
