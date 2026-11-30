package com.eventtix.infra;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.World;
import com.eventtix.domain.Booking;
import com.eventtix.domain.BookingState;
import com.eventtix.domain.Role;
import com.eventtix.domain.SeatStatus;
import com.eventtix.service.AuthService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Requirement "second Repository implementation": the same scenario runs on memory and on files, with no change in the
 * services, and the file data is still there after a restart (a second wiring over the same folder).
 */
class StorageSwapTest {
    @TempDir Path tmp;

    /** Buy two seats with a promo, then cancel one booking; returns the total paid. */
    private long scenario(World w) {
        String jazz = w.jazz();
        w.as(Role.CUSTOMER, "alice");
        Booking b = w.s.bookings().holdBest("alice", jazz, 2);
        w.s.bookings().applyPromo(b.id(), "WELCOME10");
        long total = w.s.bookings().pay(b.id(), "tok_visa").totalCents();
        Booking second = w.s.bookings().holdBest("alice", jazz, 1);
        w.s.bookings().cancel(second.id());
        w.as(Role.STAFF, "gate");
        w.s.tickets().checkIn(w.s.tickets().forEvent(jazz).get(0).code());
        return total;
    }

    @Test void memoryAndFileGiveTheSameAnswers() {
        World mem = new World("memory", tmp);
        World file = new World("file", tmp.resolve("data"));
        assertEquals(scenario(mem), scenario(file));
        for (World w : new World[] {mem, file}) {
            assertEquals(2, w.event("Spring Jazz Night").seatMap().count(SeatStatus.SOLD));
            assertEquals(38, w.event("Spring Jazz Night").seatMap().count(SeatStatus.AVAILABLE));
        }
    }

    @Test void fileDataSurvivesARestart() throws Exception {
        Path dir = tmp.resolve("data");
        World first = new World("file", dir);
        scenario(first);
        String jazz = first.jazz();

        World second = new World("file", dir);          // "restart": new objects, same folder
        assertEquals(jazz, second.jazz(), "the demo data is not created twice");
        assertEquals(3, second.s.events().list().size());
        assertEquals(2, second.event("Spring Jazz Night").seatMap().count(SeatStatus.SOLD));
        second.as(Role.CUSTOMER, "alice");
        assertEquals(2, second.s.tickets().mine("alice").size());
        assertEquals(2, second.s.bookings().forCustomer("alice").size());
        assertEquals(1, second.s.bookings().forCustomer("alice").stream().filter(x -> x.state() == BookingState.PAID).count());
        second.as(Role.ADMIN, "admin");
        assertEquals(1, second.s.promos().list().stream().filter(p -> p.code().equals("WELCOME10")).findFirst().orElseThrow().usedCount());
        try (var files = Files.list(dir)) {
            assertTrue(files.anyMatch(p -> p.getFileName().toString().equals("events.bin")));
        }
    }

    @Test void accountsAlsoSurviveARestartWithTheFileStore() {
        Path dir = tmp.resolve("data");
        World first = new World("file", dir);
        first.s.auth().signUp("carol", "carol-secret-1", Role.CUSTOMER);
        World second = new World("file", dir);
        assertEquals(Role.CUSTOMER, second.s.auth().login("carol", "carol-secret-1").role());
        assertEquals(Role.ADMIN, second.s.auth().login("admin", World.ADMIN_PASSWORD).role());
    }

    @Test void expiredHoldsAreAlsoReleasedInTheFiles() {
        Path dir = tmp.resolve("data");
        World w = new World("file", dir);
        String jazz = w.jazz();
        w.as(Role.CUSTOMER, "alice");
        w.s.bookings().holdBest("alice", jazz, 2);
        assertEquals(2, w.event("Spring Jazz Night").seatMap().count(SeatStatus.HELD));
        w.clock.advance(Duration.ofMinutes(11));
        w.s.bookings().expireHolds();
        assertEquals(0, new World("file", dir).event("Spring Jazz Night").seatMap().count(SeatStatus.HELD));
    }

    @Test void anUnknownStorageNameIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new World("sqlite", tmp));
    }
}
