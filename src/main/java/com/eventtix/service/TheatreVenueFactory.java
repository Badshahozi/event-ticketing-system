package com.eventtix.service;

import com.eventtix.domain.SeatCategory;
import com.eventtix.domain.SeatGroup;

/** A theatre: stalls (6 rows of 10, the first two VIP) and a balcony (3 rows of 12). 96 seats. */
public class TheatreVenueFactory extends VenueFactory {
    @Override protected SeatGroup createVenue(String venueName) {
        SeatGroup venue = new SeatGroup("THEATRE", venueName);
        SeatGroup stalls = new SeatGroup("STALLS", "Stalls");
        for (char r = 'A'; r <= 'F'; r++) stalls.add(row("STALLS", r, 10, r <= 'B' ? SeatCategory.VIP : SeatCategory.STANDARD));
        SeatGroup balcony = new SeatGroup("BALCONY", "Balcony");
        for (char r = 'A'; r <= 'C'; r++) balcony.add(row("BALCONY", r, 12, SeatCategory.STANDARD));
        return venue.add(stalls).add(balcony);
    }
}
