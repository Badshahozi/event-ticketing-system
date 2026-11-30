package com.eventtix.web;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.World;
import com.eventtix.domain.Role;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The REST API without a network: status codes, roles, the booking flow and the JSON shape. */
class ApiTest {
    private final World w = new World();
    private final Api api = w.s.api();

    private String tokenOf(String user, String password) {
        Api.Response r = api.handleRequest("POST", "/api/login", "{\"username\":\"" + user + "\",\"password\":\"" + password + "\"}", null);
        assertEquals(200, r.status(), String.valueOf(r.body()));
        return (String) ((Map<?, ?>) r.body()).get("token");
    }

    private String customer(String name) {
        assertEquals(201, api.handleRequest("POST", "/api/signup", "{\"username\":\"" + name + "\",\"password\":\"secret-pass-1\",\"role\":\"CUSTOMER\"}", null).status());
        return tokenOf(name, "secret-pass-1");
    }

    private String admin() { return tokenOf("admin", World.ADMIN_PASSWORD); }

    private Api.Response call(String token, String method, String path, String body) {
        return api.handleRequest(method, path, body == null ? "" : body, "Bearer " + token);
    }

    @SuppressWarnings("unchecked") private Map<String, Object> map(Api.Response r) { return (Map<String, Object>) r.body(); }
    @SuppressWarnings("unchecked") private List<Map<String, Object>> list(Api.Response r) { return (List<Map<String, Object>>) r.body(); }

    private String jazzId(String token) {
        return list(call(token, "GET", "/api/events", null)).stream().filter(e -> e.get("name").equals("Spring Jazz Night")).findFirst().orElseThrow().get("id").toString();
    }

    @Test void everythingExceptLoginAndSignupNeedsAToken() {
        assertEquals(401, api.handleRequest("GET", "/api/events", "", null).status());
        assertEquals(401, api.handleRequest("GET", "/api/events", "", "Bearer wrong").status());
        assertEquals(401, api.handleRequest("GET", "/api/me", "", "Basic abc").status());
    }

    @Test void wrongPasswordsAreRefusedAndLockedAfterFiveTries() {
        for (int i = 0; i < 5; i++) assertEquals(401, api.handleRequest("POST", "/api/login", "{\"username\":\"admin\",\"password\":\"nope-nope\"}", null).status());
        assertEquals(429, api.handleRequest("POST", "/api/login", "{\"username\":\"admin\",\"password\":\"" + World.ADMIN_PASSWORD + "\"}", null).status());
        w.clock.advance(Duration.ofSeconds(61));
        assertEquals(200, api.handleRequest("POST", "/api/login", "{\"username\":\"admin\",\"password\":\"" + World.ADMIN_PASSWORD + "\"}", null).status());
    }

    @Test void customersSeeEventsWithASeatMapTree() {
        String t = customer("alice");
        List<Map<String, Object>> events = list(call(t, "GET", "/api/events", null));
        assertEquals(3, events.size());
        assertFalse(events.get(0).containsKey("seatMap"), "the list is short, the details have the map");
        Map<String, Object> detail = map(call(t, "GET", "/api/events/" + jazzId(t), null));
        Map<String, Object> root = (Map<String, Object>) detail.get("seatMap");
        assertEquals("group", root.get("type"));
        assertFalse(((List<?>) root.get("children")).isEmpty());
        assertEquals(40, detail.get("available"));
        assertFalse(call(t, "GET", "/api/events/" + jazzId(t), null).body().toString().contains("holder"), "who holds a seat is private");
    }

    @Test void theFullPurchaseWorksThroughTheApi() {
        String t = customer("alice");
        String jazz = jazzId(t);
        Api.Response held = call(t, "POST", "/api/bookings", "{\"eventId\":\"" + jazz + "\",\"count\":2}");
        assertEquals(201, held.status());
        String id = map(held).get("id").toString();
        assertEquals("HELD", map(held).get("state"));
        assertNotNull(map(held).get("holdExpiresAt"));
        assertEquals(200, call(t, "POST", "/api/bookings/" + id + "/promo", "{\"code\":\"WELCOME10\"}").status());
        Api.Response declined = call(t, "POST", "/api/bookings/" + id + "/pay", "{\"cardToken\":\"tok_declined\"}");
        assertEquals(409, declined.status());
        assertTrue(map(declined).get("error").toString().contains("declined"));
        Api.Response paid = call(t, "POST", "/api/bookings/" + id + "/pay", "{\"cardToken\":\"tok_visa\"}");
        assertEquals(200, paid.status());
        assertEquals("PAID", map(paid).get("state"));
        List<Map<String, Object>> tickets = list(call(t, "GET", "/api/tickets", null));
        assertEquals(2, tickets.size());
        assertEquals("VALID", tickets.get(0).get("status"));
        assertEquals("Spring Jazz Night", tickets.get(0).get("eventName"));
    }

    @Test void chosenSeatsCanBeSentByIdAndTakenSeatsGiveA409() {
        String t = customer("alice");
        String jazz = jazzId(t);
        Map<String, Object> detail = map(call(t, "GET", "/api/events/" + jazz, null));
        String seat = firstSeat((Map<String, Object>) detail.get("seatMap"));
        assertEquals(201, call(t, "POST", "/api/bookings", "{\"eventId\":\"" + jazz + "\",\"seatIds\":[\"" + seat + "\"]}").status());
        String bob = customer("bob");
        assertEquals(409, call(bob, "POST", "/api/bookings", "{\"eventId\":\"" + jazz + "\",\"seatIds\":[\"" + seat + "\"]}").status());
        assertEquals(404, call(bob, "POST", "/api/bookings", "{\"eventId\":\"" + jazz + "\",\"seatIds\":[\"nope\"]}").status());
        assertEquals(400, call(bob, "POST", "/api/bookings", "{\"eventId\":\"" + jazz + "\"}").status());
        assertEquals(400, call(bob, "POST", "/api/bookings", "{\"eventId\":\"" + jazz + "\",\"seatIds\":[]}").status());
    }

    @SuppressWarnings("unchecked")
    private static String firstSeat(Map<String, Object> node) {
        if ("seat".equals(node.get("type"))) return node.get("id").toString();
        return firstSeat(((List<Map<String, Object>>) node.get("children")).get(0));
    }

    @Test void aCustomerCannotReadAnotherCustomersBooking() {
        String a = customer("alice");
        String id = map(call(a, "POST", "/api/bookings", "{\"eventId\":\"" + jazzId(a) + "\",\"count\":1}")).get("id").toString();
        String b = customer("bob");
        assertEquals(403, call(b, "GET", "/api/bookings/" + id, null).status());
        assertEquals(403, call(b, "POST", "/api/bookings/" + id + "/cancel", null).status());
        assertEquals(0, list(call(b, "GET", "/api/bookings", null)).size());
    }

    @Test void onlyAnAdministratorCreatesEventsAndPromos() {
        String c = customer("alice");
        String event = "{\"name\":\"Gala\",\"venue\":\"Club\",\"description\":\"x\",\"startsAt\":\"2027-03-01T19:00\",\"basePriceCents\":1500,\"layout\":\"hall\",\"maxSeatsPerOrder\":4}";
        assertEquals(403, call(c, "POST", "/api/events", event).status());
        assertEquals(403, call(c, "POST", "/api/promos", "{\"code\":\"ABC\",\"kind\":\"PERCENT\",\"value\":5}").status());
        String a = admin();
        Api.Response created = call(a, "POST", "/api/events", event);
        assertEquals(201, created.status());
        assertEquals(40, map(created).get("totalSeats"));
        assertEquals(201, call(a, "POST", "/api/promos", "{\"code\":\"NEWCODE\",\"kind\":\"PERCENT\",\"value\":5,\"maxUses\":0}").status());
        assertEquals(400, call(a, "POST", "/api/promos", "{\"code\":\"BAD\",\"kind\":\"PERCENT\",\"value\":500}").status());
        assertEquals(400, call(a, "POST", "/api/events", event.replace("2027-03-01T19:00", "tomorrow")).status());
    }

    @Test void cancellingAnEventThroughTheApiRefundsEveryone() {
        String c = customer("alice");
        String jazz = jazzId(c);
        String id = map(call(c, "POST", "/api/bookings", "{\"eventId\":\"" + jazz + "\",\"count\":1}")).get("id").toString();
        call(c, "POST", "/api/bookings/" + id + "/pay", "{\"cardToken\":\"tok_visa\"}");
        assertEquals(200, call(admin(), "POST", "/api/events/" + jazz + "/cancel", null).status());
        assertEquals("CANCELLED", map(call(c, "GET", "/api/bookings/" + id, null)).get("state"));
        assertEquals("VOIDED", list(call(c, "GET", "/api/tickets", null)).get(0).get("status"));
        assertEquals(409, call(admin(), "POST", "/api/events/" + jazz + "/cancel", null).status());
    }

    @Test void gateStaffCheckInOnceAndCustomersCannot() {
        String c = customer("alice");
        String id = map(call(c, "POST", "/api/bookings", "{\"eventId\":\"" + jazzId(c) + "\",\"count\":1}")).get("id").toString();
        call(c, "POST", "/api/bookings/" + id + "/pay", "{\"cardToken\":\"tok_visa\"}");
        String code = list(call(c, "GET", "/api/tickets", null)).get(0).get("code").toString();
        assertEquals(403, call(c, "POST", "/api/tickets/" + code + "/check-in", null).status());
        api.handleRequest("POST", "/api/signup", "{\"username\":\"gate1\",\"password\":\"secret-pass-1\",\"role\":\"STAFF\"}", null);
        assertEquals(401, api.handleRequest("POST", "/api/login", "{\"username\":\"gate1\",\"password\":\"secret-pass-1\"}", null).status(), "staff wait for approval");
        String a = admin();
        assertEquals(200, call(a, "POST", "/api/accounts/gate1/approve", null).status());
        String gate = tokenOf("gate1", "secret-pass-1");
        assertEquals(200, call(gate, "POST", "/api/tickets/" + code + "/check-in", null).status());
        Api.Response again = call(gate, "POST", "/api/tickets/" + code + "/check-in", null);
        assertEquals(409, again.status());
        assertEquals(404, call(gate, "POST", "/api/tickets/TKT-NOTREAL/check-in", null).status());
    }

    @Test void reportsComeAsFileContentForAdministratorsOnly() {
        String c = customer("alice");
        String jazz = jazzId(c);
        assertEquals(403, call(c, "GET", "/api/events/" + jazz + "/report/csv", null).status());
        Api.Response r = call(admin(), "GET", "/api/events/" + jazz + "/report/html", null);
        assertEquals(200, r.status());
        assertTrue(map(r).get("filename").toString().endsWith(".html"));
        assertEquals(400, call(admin(), "GET", "/api/events/" + jazz + "/report/pdf", null).status());
    }

    @Test void accountsAndTheAuditLogAreForAdministrators() {
        String c = customer("alice");
        assertEquals(403, call(c, "GET", "/api/accounts", null).status());
        assertEquals(403, call(c, "GET", "/api/audit", null).status());
        assertEquals(200, call(admin(), "GET", "/api/accounts", null).status());
        assertFalse(list(call(admin(), "GET", "/api/audit", null)).isEmpty());
    }

    @Test void theSummaryDependsOnTheRole() {
        String c = customer("alice");
        assertTrue(map(call(c, "GET", "/api/summary", null)).containsKey("myTickets"));
        Map<String, Object> adminSummary = map(call(admin(), "GET", "/api/summary", null));
        assertTrue(adminSummary.containsKey("revenueCents"));
        assertEquals(3L, adminSummary.get("upcomingEvents"));
    }

    @Test void unknownPathsAndWrongMethodsAreHandledPolitely() {
        String c = customer("alice");
        assertEquals(404, call(c, "GET", "/api/nothing", null).status());
        assertEquals(404, call(c, "GET", "/api/events/EVT-none", null).status());
        assertEquals(405, call(c, "DELETE", "/api/events", null).status());
        assertEquals(405, api.handleRequest("GET", "/api/login", "", null).status());
        assertEquals(400, api.handleRequest("POST", "/api/login", "{not json", null).status());
    }

    @Test void expiredHoldsDisappearWhenSomeoneLooksAgain() {
        String c = customer("alice");
        String jazz = jazzId(c);
        call(c, "POST", "/api/bookings", "{\"eventId\":\"" + jazz + "\",\"count\":2}");
        assertEquals(2, map(call(c, "GET", "/api/events/" + jazz, null)).get("held"));
        w.clock.advance(Duration.ofMinutes(11));
        assertEquals(0, map(call(c, "GET", "/api/events/" + jazz, null)).get("held"));
        assertEquals("EXPIRED", list(call(c, "GET", "/api/bookings", null)).get(0).get("state"));
    }

    @Test void logoutEndsTheSessionAndPasswordChangeNeedsTheOldPassword() {
        String c = customer("alice");
        int wrong = call(c, "POST", "/api/me/password", "{\"oldPassword\":\"wrong-pass-1\",\"newPassword\":\"brand-new-pass-2\"}").status();
        assertTrue(wrong == 401 || wrong == 403, "a wrong old password is refused, was " + wrong);
        assertEquals(200, call(c, "POST", "/api/me/password", "{\"oldPassword\":\"secret-pass-1\",\"newPassword\":\"brand-new-pass-2\"}").status());
        String again = tokenOf("alice", "brand-new-pass-2");
        assertEquals(200, call(again, "POST", "/api/logout", null).status());
        assertEquals(401, call(again, "GET", "/api/me", null).status());
    }

    @Test void theSessionRoleIsResetForEveryRequest() {
        String c = customer("alice");
        String a = admin();
        call(a, "GET", "/api/events", null);
        assertEquals(403, call(c, "GET", "/api/promos", null).status(), "a customer request right after an admin request is still a customer request");
        w.as(Role.CUSTOMER, "x");
    }
}
