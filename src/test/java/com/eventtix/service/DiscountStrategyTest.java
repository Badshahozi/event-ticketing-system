package com.eventtix.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Strategy (L8): each promo kind is one small class with one method; new kinds do not touch the old ones. */
class DiscountStrategyTest {
    private final List<Long> prices = List.of(2500L, 2500L, 5000L, 1000L);   // 11000 in total

    @Test void percentTakesAShareOfTheWholeOrder() {
        assertEquals(1100, new PercentDiscount(10).discountCents(prices));
        assertEquals(11000, new PercentDiscount(100).discountCents(prices));
        assertEquals(0, new PercentDiscount(10).discountCents(List.of()));
    }

    @Test void percentRejectsValuesOutsideOneToHundred() {
        assertThrows(IllegalArgumentException.class, () -> new PercentDiscount(0));
        assertThrows(IllegalArgumentException.class, () -> new PercentDiscount(101));
    }

    @Test void fixedTakesAnAmountButNeverMoreThanTheOrder() {
        assertEquals(500, new FixedDiscount(500).discountCents(prices));
        assertEquals(1500, new FixedDiscount(5000).discountCents(List.of(1500L)));
        assertThrows(IllegalArgumentException.class, () -> new FixedDiscount(0));
    }

    @Test void buyNGetOneFreeGivesTheCheapestSeatOfEveryCompleteGroup() {
        // buy 3, get 1 free: the four seats form one group, the cheapest (10.00) is free
        assertEquals(1000, new BuyNGetOneFreeDiscount(3).discountCents(prices));
        assertEquals(0, new BuyNGetOneFreeDiscount(3).discountCents(List.of(2500L, 2500L, 2500L)));
        // eight seats are two groups of four
        assertEquals(2000, new BuyNGetOneFreeDiscount(3).discountCents(List.of(1000L, 1000L, 1000L, 1000L, 1000L, 1000L, 1000L, 1000L)));
        assertThrows(IllegalArgumentException.class, () -> new BuyNGetOneFreeDiscount(0));
        assertThrows(IllegalArgumentException.class, () -> new BuyNGetOneFreeDiscount(10));
    }

    @Test void aDiscountFactoryBuildsTheStrategyFromTheStoredValue() {
        DiscountFactory factory = v -> new FixedDiscount(v);
        assertEquals(700, factory.create(700).discountCents(prices));
    }

    @Test void aBrandNewKindNeedsNoChangeToExistingClasses() {
        DiscountStrategy halfOfTheMostExpensive = p -> p.stream().mapToLong(Long::longValue).max().orElse(0) / 2;
        assertEquals(2500, halfOfTheMostExpensive.discountCents(prices));
    }
}
