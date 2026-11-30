package com.eventtix.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** A few events and promo codes so the application is not empty the first time it starts. */
public final class DemoData {
    private DemoData() { }

    public static void seed(EventOperations events, PromoOperations promos, Clock clock) {
        if (!events.list().isEmpty()) return;
        Instant now = clock.instant().truncatedTo(ChronoUnit.HOURS);
        events.create(new EventSpec("Hamlet", "City Theatre", "Shakespeare, new staging.", now.plus(Duration.ofDays(10)).plus(Duration.ofHours(19)),
                null, null, 2500, "theatre", 6));
        events.create(new EventSpec("Spring Jazz Night", "Blue Hall", "Quartet and guests.", now.plus(Duration.ofDays(20)).plus(Duration.ofHours(20)),
                null, null, 3000, "hall", 6));
        events.create(new EventSpec("Rock Arena Tour", "Central Arena", "One night only.", now.plus(Duration.ofDays(40)).plus(Duration.ofHours(19)),
                null, null, 6000, "arena", 8));
        promos.create("WELCOME10", "PERCENT", 10, null, null, 0, null);
        promos.create("STUDENT5", "FIXED", 500, null, null, 0, null);
        promos.create("GROUP3", "BUY_N_GET_ONE", 3, null, null, 0, null);
    }
}
