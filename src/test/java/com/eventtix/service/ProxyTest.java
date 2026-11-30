package com.eventtix.service;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.World;
import com.eventtix.domain.Booking;
import com.eventtix.domain.Role;
import java.time.Duration;
import org.junit.jupiter.api.Test;

/** Proxy (L11): the secured services check who is asking before the real service runs. */
class ProxyTest {
    private final World w = new World();
    private final String jazz = w.jazz();

    private EventSpec spec() {
        return new EventSpec("Late Show", "Club", "", w.clock.instant().plus(Duration.ofDays(5)), null, null, 1000, "hall", 4);
    }

    @Test void onlyAnAdministratorCreatesOrCancelsEvents() {
        for (Role r : new Role[] {Role.CUSTOMER, Role.STAFF}) {
            w.as(r, "x");
            assertThrows(AccessDeniedException.class, () -> w.s.events().create(spec()));
            assertThrows(AccessDeniedException.class, () -> w.s.events().cancel(jazz));
        }
        w.as(Role.ADMIN, "admin");
        assertNotNull(w.s.events().create(spec()));
    }

    @Test void everybodyCanLookAtTheEvents() {
        for (Role r : Role.values()) {
            w.as(r, "x");
            assertEquals(3, w.s.events().list().size());
            assertNotNull(w.s.events().get(jazz));
        }
    }

    @Test void onlyAnAdministratorManagesPromosAndReports() {
        w.as(Role.STAFF, "gate");
        assertThrows(AccessDeniedException.class, () -> w.s.promos().list());
        assertThrows(AccessDeniedException.class, () -> w.s.promos().create("ABC", "PERCENT", 5, null, null, 0, null));
        assertThrows(AccessDeniedException.class, () -> w.s.reports().salesReport(jazz, "csv"));
        w.as(Role.CUSTOMER, "alice");
        assertThrows(AccessDeniedException.class, () -> w.s.promos().list());
    }

    @Test void aCustomerOnlyBooksForThemselves() {
        w.as(Role.CUSTOMER, "alice");
        assertThrows(AccessDeniedException.class, () -> w.s.bookings().holdBest("bob", jazz, 1));
    }

    @Test void aCustomerCannotTouchSomeoneElsesBooking() {
        w.as(Role.CUSTOMER, "alice");
        Booking b = w.s.bookings().holdBest("alice", jazz, 1);
        w.as(Role.CUSTOMER, "bob");
        assertThrows(AccessDeniedException.class, () -> w.s.bookings().get(b.id()));
        assertThrows(AccessDeniedException.class, () -> w.s.bookings().pay(b.id(), "tok_visa"));
        assertThrows(AccessDeniedException.class, () -> w.s.bookings().cancel(b.id()));
        assertThrows(AccessDeniedException.class, () -> w.s.bookings().applyPromo(b.id(), "WELCOME10"));
        assertThrows(AccessDeniedException.class, () -> w.s.bookings().forCustomer("alice"));
        assertThrows(AccessDeniedException.class, () -> w.s.bookings().forEvent(jazz));
    }

    @Test void staffCanSeeBookingsOfAnEventButAdminCanAlsoCancelThem() {
        w.as(Role.CUSTOMER, "alice");
        Booking b = w.s.bookings().holdBest("alice", jazz, 1);
        w.as(Role.STAFF, "gate");
        assertEquals(1, w.s.bookings().forEvent(jazz).size());
        assertThrows(AccessDeniedException.class, () -> w.s.bookings().cancel(b.id()));
        w.as(Role.ADMIN, "admin");
        assertNotNull(w.s.bookings().cancel(b.id()));
    }

    @Test void ticketsBelongToTheirOwnerAndTheGate() {
        w.as(Role.CUSTOMER, "alice");
        Booking b = w.s.bookings().holdBest("alice", jazz, 1);
        w.s.bookings().pay(b.id(), "tok_visa");
        String code = w.s.tickets().mine("alice").get(0).code();
        assertThrows(AccessDeniedException.class, () -> w.s.tickets().mine("bob"));
        assertThrows(AccessDeniedException.class, () -> w.s.tickets().checkIn(code));
        assertThrows(AccessDeniedException.class, () -> w.s.tickets().verify(code));
        assertThrows(AccessDeniedException.class, () -> w.s.tickets().forEvent(jazz));
        w.as(Role.STAFF, "gate");
        assertEquals(1, w.s.tickets().mine("alice").size());
        assertNotNull(w.s.tickets().checkIn(code));
    }

    @Test void theSessionRoleDecidesNotTheUsernameChosenByTheCaller() {
        w.as(Role.CUSTOMER, "admin");   // a customer who picked the name "admin" is still a customer
        assertThrows(AccessDeniedException.class, () -> w.s.promos().list());
    }
}
