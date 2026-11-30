package com.eventtix.service;

/** Makes the {@link DiscountStrategy} for one kind of promo code from the value stored with the code. */
@FunctionalInterface
public interface DiscountFactory {
    DiscountStrategy create(long value);
}
