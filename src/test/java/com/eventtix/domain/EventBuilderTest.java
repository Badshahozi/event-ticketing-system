package com.eventtix.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Builder (L9): an event has many fields; the builder checks them all before an Event exists. */
class EventBuilderTest {
    private final Instant start = Instant.parse("2027-01-10T19:00:00Z");

    private Event.Builder valid() {
        SeatGroup map = new SeatGroup("m", "Map");
        map.add(new Seat("m-1", "A1", SeatCategory.STANDARD)).add(new Seat("m-2", "A2", SeatCategory.VIP)).add(new Seat("m-3", "A3", SeatCategory.ACCESSIBLE));
        return Event.builder("EVT-1").name("Gala").venue("Hall").startsAt(start).basePriceCents(2000).maxSeatsPerOrder(4).seatMap(map);
    }

    @Test void aValidEventGetsSensibleDefaults() {
        Event e = valid().build();
        assertEquals("Gala", e.name());
        assertEquals(start, e.saleClosesAt(), "sales close at the start when nothing else is said");
        assertEquals(Instant.EPOCH, e.saleOpensAt());
        assertEquals("", e.description());
        assertFalse(e.isCancelled());
    }

    @Test void seatCategoriesChangeThePrice() {
        Event e = valid().build();
        assertEquals(2000, e.priceOf(e.seat("m-1").orElseThrow()));
        assertEquals(4000, e.priceOf(e.seat("m-2").orElseThrow()));
        assertEquals(2000, e.priceOf(e.seat("m-3").orElseThrow()));
    }

    @Test void salesAreOpenOnlyBetweenOpeningAndClosing() {
        Event e = valid().saleOpensAt(Instant.parse("2026-12-01T00:00:00Z")).saleClosesAt(Instant.parse("2027-01-01T00:00:00Z")).build();
        assertFalse(e.isOnSale(Instant.parse("2026-11-30T23:59:59Z")));
        assertTrue(e.isOnSale(Instant.parse("2026-12-15T00:00:00Z")));
        assertFalse(e.isOnSale(Instant.parse("2027-01-01T00:00:00Z")));
    }

    @Test void aCancelledEventIsNeverOnSale() {
        Event e = valid().build();
        e.cancel();
        assertTrue(e.isCancelled());
        assertFalse(e.isOnSale(Instant.parse("2026-12-15T00:00:00Z")));
    }

    @Test void missingOrWrongFieldsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> valid().name(" ").build());
        assertThrows(IllegalArgumentException.class, () -> valid().venue(null).build());
        assertThrows(IllegalArgumentException.class, () -> valid().startsAt(null).build());
        assertThrows(IllegalArgumentException.class, () -> valid().basePriceCents(-1).build());
        assertThrows(IllegalArgumentException.class, () -> valid().maxSeatsPerOrder(0).build());
        assertThrows(IllegalArgumentException.class, () -> valid().maxSeatsPerOrder(100).build());
        assertThrows(IllegalArgumentException.class, () -> valid().seatMap(null).build());
        assertThrows(IllegalArgumentException.class, () -> valid().saleClosesAt(start.plusSeconds(1)).build());
    }
}
