package com.eventtix.service;

import com.eventtix.domain.Seat;
import com.eventtix.domain.SeatGroup;
import com.eventtix.domain.SeatMapNode;

import java.util.HashSet;
import java.util.Set;

/**
 * Factory Method (L3): every venue layout builds its seat map its own way ({@link #createVenue}), but the
 * final {@link #create} always checks the result (unique ids, at least one seat), so no layout can skip it.
 */
public abstract class VenueFactory {
    /** The layout decides how many sections, rows and seats there are. */
    protected abstract SeatGroup createVenue(String venueName);

    public final SeatGroup create(String venueName) {
        SeatGroup venue = createVenue(venueName);
        if (venue.totalSeats() == 0) throw new IllegalStateException("A venue needs at least one seat");
        Set<String> ids = new HashSet<>();
        check(venue, ids);
        return venue;
    }

    private static void check(SeatMapNode node, Set<String> ids) {
        if (!ids.add(node.id())) throw new IllegalStateException("Duplicate id in the seat map: " + node.id());
        if (node instanceof SeatGroup g) for (SeatMapNode c : g.children()) check(c, ids);
    }

    /** Helper for layouts: a row "A" of n seats named A1..An, with the same category. */
    protected static SeatGroup row(String sectionId, char letter, int seats, com.eventtix.domain.SeatCategory category) {
        SeatGroup row = new SeatGroup(sectionId + "-" + letter, "Row " + letter);
        for (int i = 1; i <= seats; i++) {
            row.add(new Seat(sectionId + "-" + letter + "-" + i, "" + letter + i, category));
        }
        return row;
    }
}
