package com.eventtix.service;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.domain.Seat;
import com.eventtix.domain.SeatCategory;
import com.eventtix.domain.SeatGroup;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Factory Method (L3): each layout builds its own seat map; the base class always checks the result. */
class VenueFactoryTest {
    @Test void everyLayoutHasUniqueSeatIds() {
        for (VenueFactory f : new VenueFactory[] {new HallVenueFactory(), new TheatreVenueFactory(), new ArenaVenueFactory()}) {
            Set<String> ids = new HashSet<>();
            for (Seat s : f.create("Test")) assertTrue(ids.add(s.id()), "duplicate " + s.id());
            assertEquals(f.create("Test").totalSeats(), ids.size());
        }
    }

    @Test void layoutsMixSeatCategories() {
        boolean vip = false, accessible = false;
        for (Seat s : new TheatreVenueFactory().create("T")) vip |= s.category() == SeatCategory.VIP;
        for (Seat s : new ArenaVenueFactory().create("A")) accessible |= s.category() == SeatCategory.ACCESSIBLE;
        assertTrue(vip, "the first rows of the theatre are VIP");
        assertTrue(accessible, "the arena has accessible seats");
    }

    @Test void aNewLayoutIsJustOneNewSubclass() {
        VenueFactory tiny = new VenueFactory() {
            @Override protected SeatGroup createVenue(String name) {
                SeatGroup g = new SeatGroup("tiny", name);
                g.add(row("tiny", 'A', 2, SeatCategory.STANDARD));
                return g;
            }
        };
        assertEquals(2, tiny.create("Tiny stage").totalSeats());
    }

    @Test void aLayoutWithoutSeatsIsRefused() {
        VenueFactory empty = new VenueFactory() {
            @Override protected SeatGroup createVenue(String name) { return new SeatGroup("e", name); }
        };
        assertThrows(IllegalStateException.class, () -> empty.create("Nothing"));
    }

    @Test void aLayoutWithDuplicateIdsIsRefused() {
        VenueFactory twice = new VenueFactory() {
            @Override protected SeatGroup createVenue(String name) {
                SeatGroup g = new SeatGroup("dup", name);
                g.add(new Seat("same", "A1", SeatCategory.STANDARD)).add(new Seat("same", "A2", SeatCategory.STANDARD));
                return g;
            }
        };
        assertThrows(IllegalStateException.class, () -> twice.create("Oops"));
    }
}
