package com.eventtix.service;

import com.eventtix.domain.SeatCategory;
import com.eventtix.domain.SeatGroup;

/** A small hall: one section of 5 rows with 8 seats (40 seats). Good for demos and tests. */
public class HallVenueFactory extends VenueFactory {
    @Override protected SeatGroup createVenue(String venueName) {
        SeatGroup venue = new SeatGroup("HALL", venueName);
        SeatGroup main = new SeatGroup("MAIN", "Main floor");
        for (char r = 'A'; r <= 'E'; r++) main.add(row("MAIN", r, 8, r == 'A' ? SeatCategory.VIP : SeatCategory.STANDARD));
        return venue.add(main);
    }
}
