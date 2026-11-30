package com.eventtix.service;

import com.eventtix.domain.SeatCategory;
import com.eventtix.domain.SeatGroup;

/** An arena with a VIP floor (3 rows of 10), a lower ring (6 rows of 14, row A accessible) and an upper ring (4 rows of 16). 178 seats. */
public class ArenaVenueFactory extends VenueFactory {
    @Override protected SeatGroup createVenue(String venueName) {
        SeatGroup venue = new SeatGroup("ARENA", venueName);
        SeatGroup floor = new SeatGroup("FLOOR", "VIP floor");
        for (char r = 'A'; r <= 'C'; r++) floor.add(row("FLOOR", r, 10, SeatCategory.VIP));
        SeatGroup lower = new SeatGroup("LOWER", "Lower ring");
        for (char r = 'A'; r <= 'F'; r++) lower.add(row("LOWER", r, 14, r == 'A' ? SeatCategory.ACCESSIBLE : SeatCategory.STANDARD));
        SeatGroup upper = new SeatGroup("UPPER", "Upper ring");
        for (char r = 'A'; r <= 'D'; r++) upper.add(row("UPPER", r, 16, SeatCategory.STANDARD));
        return venue.add(floor).add(lower).add(upper);
    }
}
