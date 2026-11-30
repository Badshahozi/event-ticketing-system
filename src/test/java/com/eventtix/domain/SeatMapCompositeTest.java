package com.eventtix.domain;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.service.ArenaVenueFactory;
import com.eventtix.service.HallVenueFactory;
import com.eventtix.service.TheatreVenueFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Iterator;
import org.junit.jupiter.api.Test;

/** Composite (L10) and Iterator (L6): a venue, sections, rows and seats are all one kind of node. */
class SeatMapCompositeTest {
    private static SeatGroup small() {
        SeatGroup venue = new SeatGroup("V", "Venue");
        SeatGroup section = new SeatGroup("V-S", "Section");
        SeatGroup row = new SeatGroup("V-S-A", "Row A");
        row.add(new Seat("V-S-A-1", "A1", SeatCategory.STANDARD)).add(new Seat("V-S-A-2", "A2", SeatCategory.VIP));
        section.add(row);
        venue.add(section).add(new Seat("V-X", "X1", SeatCategory.ACCESSIBLE));
        return venue;
    }

    @Test void aGroupCountsTheSeatsOfAllItsDescendants() {
        SeatGroup venue = small();
        assertEquals(3, venue.totalSeats());
        assertEquals(3, venue.count(SeatStatus.AVAILABLE));
        assertEquals(0, venue.count(SeatStatus.SOLD));
    }

    @Test void aSingleSeatIsAlsoANode() {
        Seat seat = new Seat("s", "A1", SeatCategory.STANDARD);
        assertEquals(1, seat.totalSeats());
        assertEquals(1, seat.count(SeatStatus.AVAILABLE));
        assertTrue(seat.findSeat("s").isPresent());
        assertTrue(seat.findSeat("other").isEmpty());
    }

    @Test void findSeatSearchesTheWholeTree() {
        SeatGroup venue = small();
        assertEquals("A2", venue.findSeat("V-S-A-2").orElseThrow().name());
        assertTrue(venue.findSeat("nope").isEmpty());
    }

    @Test void theIteratorVisitsEverySeatDepthFirstWithoutKnowingTheShape() {
        List<String> names = new ArrayList<>();
        for (Seat s : small()) names.add(s.name());
        assertEquals(List.of("A1", "A2", "X1"), names);
    }

    @Test void theIteratorEndsWithNoSuchElement() {
        Iterator<Seat> it = new SeatGroup("e", "empty").iterator();
        assertFalse(it.hasNext());
        assertThrows(NoSuchElementException.class, it::next);
    }

    @Test void changesInsideAreVisibleFromTheTop() {
        SeatGroup venue = small();
        venue.findSeat("V-S-A-1").orElseThrow().hold("B1");
        assertEquals(1, venue.count(SeatStatus.HELD));
        assertEquals(2, venue.count(SeatStatus.AVAILABLE));
    }

    @Test void rowsAreTheGroupsThatDirectlyHoldSeats() {
        List<SeatGroup> rows = small().rows();   // "Row A" and the venue itself (it holds seat X1 directly)
        assertEquals(2, rows.size());
        assertEquals("Venue", rows.get(0).name());
        assertEquals("Row A", rows.get(1).name());
    }

    @Test void childrenCannotBeChangedFromOutside() {
        assertThrows(UnsupportedOperationException.class, () -> small().children().add(new Seat("z", "Z", SeatCategory.STANDARD)));
    }

    @Test void theThreeRealLayoutsHaveTheDocumentedSizes() {
        assertEquals(40, new HallVenueFactory().create("Hall").totalSeats());
        assertEquals(96, new TheatreVenueFactory().create("Theatre").totalSeats());
        assertEquals(178, new ArenaVenueFactory().create("Arena").totalSeats());
    }
}
