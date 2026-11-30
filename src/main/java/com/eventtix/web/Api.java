package com.eventtix.web;

import com.eventtix.domain.AccountStatus;
import com.eventtix.domain.Booking;
import com.eventtix.domain.BookingState;
import com.eventtix.domain.Event;
import com.eventtix.domain.PromoCode;
import com.eventtix.domain.Role;
import com.eventtix.domain.Seat;
import com.eventtix.domain.SeatGroup;
import com.eventtix.domain.SeatMapNode;
import com.eventtix.domain.SeatStatus;
import com.eventtix.domain.Ticket;
import com.eventtix.domain.TixEvent;
import com.eventtix.service.AccessDeniedException;
import com.eventtix.service.AccountView;
import com.eventtix.service.AuditLogListener;
import com.eventtix.service.AuthService;
import com.eventtix.service.AuthenticationException;
import com.eventtix.service.BookingOperations;
import com.eventtix.service.EventOperations;
import com.eventtix.service.EventSpec;
import com.eventtix.service.IssuedReport;
import com.eventtix.service.NotFoundException;
import com.eventtix.service.PromoOperations;
import com.eventtix.service.RateLimitedException;
import com.eventtix.service.ReportOperations;
import com.eventtix.service.SessionContext;
import com.eventtix.service.TicketOperations;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST API logic (no sockets here, so it can be unit-tested). It only calls services (through their protection proxies).
 * Public endpoints: POST /api/login and POST /api/signup. Everything else needs "Authorization: Bearer &lt;token&gt;".
 * Resources: events (and their seat map, report, bookings, tickets), bookings, tickets, promos, accounts, summary, audit.
 */
public class Api {
    public record Response(int status, Object body) { }

    private static class ApiException extends RuntimeException {
        final int status;
        ApiException(int status, String message) { super(message); this.status = status; }
    }

    private final AuthService auth;
    private final EventOperations events;
    private final BookingOperations bookings;
    private final TicketOperations tickets;
    private final PromoOperations promos;
    private final ReportOperations reports;
    private final SessionContext session;
    private final AuditLogListener audit;
    private final Clock clock;

    public Api(AuthService auth, EventOperations events, BookingOperations bookings, TicketOperations tickets, PromoOperations promos,
               ReportOperations reports, SessionContext session, AuditLogListener audit, Clock clock) {
        this.auth = auth;
        this.events = events;
        this.bookings = bookings;
        this.tickets = tickets;
        this.promos = promos;
        this.reports = reports;
        this.session = session;
        this.audit = audit;
        this.clock = clock;
    }

    /** Entry point for the web server: logs in, or checks the Bearer token, then routes the request. */
    public Response handleRequest(String method, String path, String bodyText, String authorization) {
        String clean = path.replaceAll("^/+|/+$", "");
        try {
            if (clean.equals("api/login")) {
                if (!method.equals("POST")) return notAllowed();
                Map<String, Object> b = Json.parseObject(bodyText);
                return ok(loginJson(auth.login(str(b, "username"), str(b, "password"))));
            }
            if (clean.equals("api/signup")) {
                if (!method.equals("POST")) return notAllowed();
                Map<String, Object> b = Json.parseObject(bodyText);
                AccountView a = auth.signUp(str(b, "username"), str(b, "password"), accountType(b));
                Map<String, Object> out = accountJson(a);
                out.put("message", a.status() == AccountStatus.ACTIVE
                        ? "Account created. You can sign in now."
                        : "Request sent. You can sign in after the administrator approves it.");
                return created(out);
            }
            String token = authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)
                    ? authorization.substring(7).trim() : null;
            AuthService.Login who = auth.authenticate(token).orElseThrow(() -> new AuthenticationException("Please sign in"));
            if (clean.equals("api/logout")) {
                auth.logout(token);
                return ok(Map.of("loggedOut", true));
            }
            if (clean.equals("api/me/password")) {
                if (!method.equals("POST")) return notAllowed();
                Map<String, Object> b = Json.parseObject(bodyText);
                auth.changePassword(who.username(), token, str(b, "oldPassword"), str(b, "newPassword"));
                return ok(Map.of("changed", true));
            }
            if (clean.equals("api/me")) {
                Map<String, Object> me = loginJson(who);
                me.remove("token");
                return ok(me);
            }
            if (clean.equals("api/accounts") || clean.startsWith("api/accounts/")) return accounts(method, clean, who);
            session.switchTo(who.role(), who.username());
            bookings.expireHolds();
            return route(method, clean.split("/"), Json.parseObject(bodyText), who);
        } catch (AuthenticationException e) {
            return error(401, e.getMessage());
        } catch (RateLimitedException e) {
            return error(429, e.getMessage());
        } catch (AccessDeniedException e) {
            return error(403, e.getMessage());
        } catch (NotFoundException e) {
            return error(404, e.getMessage());
        } catch (ApiException e) {
            return error(e.status, e.getMessage());
        } catch (IllegalArgumentException e) {
            return error(400, e.getMessage());
        } catch (IllegalStateException e) {
            return error(409, e.getMessage());
        }
    }

    // ------------------------------------------------------------------ routing

    private Response route(String method, String[] p, Map<String, Object> body, AuthService.Login who) {
        if (p.length < 2 || !p[0].equals("api")) throw new NotFoundException("Unknown endpoint");
        return switch (p[1]) {
            case "summary" -> get(method) ? ok(summary(who)) : notAllowed();
            case "layouts" -> get(method) ? ok(events.layouts()) : notAllowed();
            case "promo-kinds" -> get(method) ? ok(promos.kinds()) : notAllowed();
            case "audit" -> get(method) ? ok(audit(who)) : notAllowed();
            case "events" -> eventRoutes(method, p, body, who);
            case "bookings" -> bookingRoutes(method, p, body, who);
            case "tickets" -> ticketRoutes(method, p, who);
            case "promos" -> promoRoutes(method, p, body);
            default -> throw new NotFoundException("Unknown endpoint /" + String.join("/", p));
        };
    }

    private Response eventRoutes(String method, String[] p, Map<String, Object> body, AuthService.Login who) {
        if (p.length == 2) {
            if (get(method)) return ok(events.list().stream().map(e -> eventJson(e, false)).toList());
            if (method.equals("POST")) return created(eventJson(events.create(eventSpec(body)), false));
            return notAllowed();
        }
        String id = p[2];
        if (p.length == 3) return get(method) ? ok(eventJson(events.get(id), true)) : notAllowed();
        String action = p[3];
        return switch (action) {
            case "cancel" -> method.equals("POST") ? ok(eventJson(events.cancel(id), false)) : notAllowed();
            case "bookings" -> get(method) ? ok(bookings.forEvent(id).stream().map(this::bookingJson).toList()) : notAllowed();
            case "tickets" -> get(method) ? ok(tickets.forEvent(id).stream().map(this::ticketJson).toList()) : notAllowed();
            case "report" -> {
                if (!get(method)) yield notAllowed();
                IssuedReport r = reports.salesReport(id, p.length > 4 ? p[4] : "csv");
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("filename", r.filename());
                out.put("contentType", r.contentType());
                out.put("content", r.content());
                yield ok(out);
            }
            default -> throw new NotFoundException("Unknown endpoint /" + String.join("/", p));
        };
    }

    private Response bookingRoutes(String method, String[] p, Map<String, Object> body, AuthService.Login who) {
        if (p.length == 2) {
            if (get(method)) return ok(bookings.forCustomer(who.username()).stream().map(this::bookingJson).toList());
            if (!method.equals("POST")) return notAllowed();
            String eventId = str(body, "eventId");
            Object ids = body.get("seatIds");
            Booking b;
            if (ids instanceof List<?> list) {
                List<String> seatIds = new ArrayList<>();
                for (Object o : list) seatIds.add(String.valueOf(o));
                b = bookings.hold(who.username(), eventId, seatIds);
            } else if (body.get("count") != null) {
                b = bookings.holdBest(who.username(), eventId, (int) num(body, "count", 0));
            } else {
                throw new IllegalArgumentException("Send seatIds, or a count for the best available seats");
            }
            return created(bookingJson(b));
        }
        String id = p[2];
        if (p.length == 3) return get(method) ? ok(bookingJson(bookings.get(id))) : notAllowed();
        if (!method.equals("POST")) return notAllowed();
        return switch (p[3]) {
            case "promo" -> ok(bookingJson(bookings.applyPromo(id, str(body, "code"))));
            case "pay" -> ok(bookingJson(bookings.pay(id, str(body, "cardToken"))));
            case "cancel" -> ok(bookingJson(bookings.cancel(id)));
            default -> throw new NotFoundException("Unknown endpoint /" + String.join("/", p));
        };
    }

    private Response ticketRoutes(String method, String[] p, AuthService.Login who) {
        if (p.length == 2) return get(method) ? ok(tickets.mine(who.username()).stream().map(this::ticketJson).toList()) : notAllowed();
        if (p.length == 3) return get(method) ? ok(ticketJson(tickets.verify(p[2]))) : notAllowed();
        if (p.length == 4 && p[3].equals("check-in")) return method.equals("POST") ? ok(ticketJson(tickets.checkIn(p[2]))) : notAllowed();
        throw new NotFoundException("Unknown endpoint /" + String.join("/", p));
    }

    private Response promoRoutes(String method, String[] p, Map<String, Object> body) {
        if (p.length != 2) throw new NotFoundException("Unknown endpoint /" + String.join("/", p));
        if (get(method)) return ok(promos.list().stream().map(Api::promoJson).toList());
        if (!method.equals("POST")) return notAllowed();
        PromoCode created = promos.create(str(body, "code"), str(body, "kind"), (long) num(body, "value", 0),
                instant(body, "validFrom"), instant(body, "validUntil"), (int) num(body, "maxUses", 0), str(body, "eventId"));
        return created(promoJson(created));
    }

    /** Administrator only: GET /api/accounts, POST /api/accounts/{username}/approve, /reject or /reset-password. */
    private Response accounts(String method, String clean, AuthService.Login who) {
        if (who.role() != Role.ADMIN) return error(403, "Only an administrator can manage accounts");
        String[] p = clean.split("/");
        if (p.length == 2) return get(method) ? ok(auth.listAccounts().stream().map(Api::accountJson).toList()) : notAllowed();
        if (p.length != 4 || !method.equals("POST")) return method.equals("POST") ? error(404, "Unknown endpoint /" + clean) : notAllowed();
        return switch (p[3]) {
            case "approve" -> ok(accountJson(auth.approve(who.username(), p[2])));
            case "reject" -> ok(accountJson(auth.reject(who.username(), p[2])));
            case "reset-password" -> ok(Map.of("username", p[2].trim().toLowerCase(), "temporaryPassword", auth.resetPassword(who.username(), p[2])));
            default -> error(404, "Unknown endpoint /" + clean);
        };
    }

    // ------------------------------------------------------------------ summary and audit

    private Map<String, Object> summary(AuthService.Login who) {
        Map<String, Object> m = new LinkedHashMap<>();
        List<Event> all = events.list();
        Instant now = clock.instant();
        m.put("role", who.role().name());
        m.put("upcomingEvents", all.stream().filter(e -> !e.isCancelled() && e.startsAt().isAfter(now)).count());
        if (who.role() == Role.CUSTOMER) {
            List<Booking> mine = bookings.forCustomer(who.username());
            m.put("myBookings", mine.stream().filter(b -> b.state().isActive()).count());
            m.put("myTickets", tickets.mine(who.username()).stream().filter(t -> !t.isVoided()).count());
            return m;
        }
        long sold = 0, held = 0, total = 0, revenue = 0, paid = 0;
        for (Event e : all) {
            sold += e.seatMap().count(SeatStatus.SOLD);
            held += e.seatMap().count(SeatStatus.HELD);
            total += e.seatMap().totalSeats();
            for (Booking b : bookings.forEvent(e.id())) {
                if (b.state() == BookingState.PAID) { revenue += b.totalCents(); paid++; }
            }
        }
        m.put("seatsTotal", total);
        m.put("seatsSold", sold);
        m.put("seatsHeld", held);
        m.put("paidBookings", paid);
        if (who.role() == Role.ADMIN) m.put("revenueCents", revenue);
        return m;
    }

    private List<Object> audit(AuthService.Login who) {
        if (who.role() != Role.ADMIN) throw new AccessDeniedException("Only an administrator can see the activity log");
        List<Object> out = new ArrayList<>();
        for (TixEvent e : audit.recent()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("type", e.type().name());
            m.put("eventId", e.eventId());
            m.put("bookingId", e.bookingId());
            m.put("customer", e.customer());
            m.put("detail", e.detail());
            m.put("at", e.at().toString());
            out.add(m);
        }
        return out;
    }

    // ------------------------------------------------------------------ JSON views

    private Map<String, Object> eventJson(Event e, boolean withSeatMap) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.id());
        m.put("name", e.name());
        m.put("venue", e.venue());
        m.put("description", e.description());
        m.put("startsAt", e.startsAt().toString());
        m.put("saleClosesAt", e.saleClosesAt().toString());
        m.put("basePriceCents", e.basePriceCents());
        m.put("maxSeatsPerOrder", e.maxSeatsPerOrder());
        m.put("cancelled", e.isCancelled());
        m.put("onSale", e.isOnSale(clock.instant()));
        m.put("totalSeats", e.seatMap().totalSeats());
        m.put("available", e.seatMap().count(SeatStatus.AVAILABLE));
        m.put("held", e.seatMap().count(SeatStatus.HELD));
        m.put("sold", e.seatMap().count(SeatStatus.SOLD));
        if (withSeatMap) m.put("seatMap", nodeJson(e, e.seatMap()));
        return m;
    }

    /** The seat map as a tree: groups with children, seats with status and price. Who holds a seat is not shown. */
    private Map<String, Object> nodeJson(Event e, SeatMapNode node) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", node.id());
        m.put("name", node.name());
        if (node instanceof Seat s) {
            m.put("type", "seat");
            m.put("category", s.category().name());
            m.put("status", s.status().name());
            m.put("priceCents", e.priceOf(s));
        } else {
            m.put("type", "group");
            List<Object> children = new ArrayList<>();
            for (SeatMapNode c : ((SeatGroup) node).children()) children.add(nodeJson(e, c));
            m.put("children", children);
        }
        return m;
    }

    private Map<String, Object> bookingJson(Booking b) {
        Map<String, Object> m = new LinkedHashMap<>();
        Event event = events.get(b.eventId());
        m.put("id", b.id());
        m.put("eventId", b.eventId());
        m.put("eventName", event.name());
        m.put("customer", b.customer());
        List<Object> seats = new ArrayList<>();
        for (String id : b.seatIds()) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("id", id);
            s.put("name", event.seat(id).map(Seat::name).orElse(id));
            s.put("priceCents", event.seat(id).map(event::priceOf).orElse(0L));
            seats.add(s);
        }
        m.put("seats", seats);
        m.put("state", b.state().name());
        m.put("subtotalCents", b.subtotalCents());
        m.put("discountCents", b.discountCents());
        m.put("totalCents", b.totalCents());
        m.put("promoCode", b.promoCode());
        m.put("createdAt", b.createdAt().toString());
        if (b.state() == BookingState.HELD) m.put("holdExpiresAt", b.hold().expiresAt().toString());
        if (b.paidAt() != null) m.put("paidAt", b.paidAt().toString());
        return m;
    }

    private Map<String, Object> ticketJson(Ticket t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", t.code());
        m.put("bookingId", t.bookingId());
        m.put("eventId", t.eventId());
        m.put("seatId", t.seatId());
        m.put("owner", t.owner());
        m.put("status", t.isVoided() ? "VOIDED" : t.isUsed() ? "USED" : "VALID");
        m.put("usedAt", t.usedAt() == null ? null : t.usedAt().toString());
        try {
            Event e = events.get(t.eventId());
            m.put("eventName", e.name());
            m.put("seatName", e.seat(t.seatId()).map(Seat::name).orElse(t.seatId()));
        } catch (NotFoundException ignored) {
            m.put("eventName", t.eventId());
        }
        return m;
    }

    private static Map<String, Object> promoJson(PromoCode p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", p.code());
        m.put("kind", p.kind());
        m.put("value", p.value());
        m.put("validFrom", p.validFrom() == null ? null : p.validFrom().toString());
        m.put("validUntil", p.validUntil() == null ? null : p.validUntil().toString());
        m.put("maxUses", p.maxUses());
        m.put("usedCount", p.usedCount());
        m.put("eventId", p.eventId());
        return m;
    }

    private static Map<String, Object> loginJson(AuthService.Login l) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("username", l.username());
        m.put("role", l.role().name());
        m.put("expiresAt", l.expiresAt().toString());
        if (l.token() != null) m.put("token", l.token());
        return m;
    }

    private static Map<String, Object> accountJson(AccountView a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("username", a.username());
        m.put("role", a.role().name());
        m.put("status", a.status().name());
        m.put("createdAt", a.createdAt().toString());
        return m;
    }

    // ------------------------------------------------------------------ input helpers

    private EventSpec eventSpec(Map<String, Object> b) {
        return new EventSpec(str(b, "name"), str(b, "venue"), str(b, "description"), instant(b, "startsAt"),
                instant(b, "saleOpensAt"), instant(b, "saleClosesAt"), (long) num(b, "basePriceCents", -1),
                str(b, "layout"), (int) num(b, "maxSeatsPerOrder", 0));
    }

    private static Role accountType(Map<String, Object> b) {
        String type = str(b, "role");
        if (type == null) return null;
        try {
            return Role.valueOf(type.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Account type must be customer, staff or admin");
        }
    }

    private static boolean get(String method) { return method.equals("GET"); }

    private static String str(Map<String, Object> b, String key) {
        Object v = b.get(key);
        return v == null ? null : String.valueOf(v);
    }

    private static double num(Map<String, Object> b, String key, double fallback) {
        Object v = b.get(key);
        if (v == null) return fallback;
        if (v instanceof Number n) return n.doubleValue();
        throw new IllegalArgumentException(key + " must be a number");
    }

    /** ISO instant ("2026-12-31T19:00:00Z") or local date-time without zone (taken as UTC). Empty means not given. */
    private static Instant instant(Map<String, Object> b, String key) {
        String v = str(b, key);
        if (v == null || v.isBlank()) return null;
        try {
            return Instant.parse(v.trim());
        } catch (DateTimeParseException e) {
            try {
                return LocalDateTime.parse(v.trim()).toInstant(ZoneOffset.UTC);
            } catch (DateTimeParseException e2) {
                throw new IllegalArgumentException(key + " must look like 2026-12-31T19:00:00Z");
            }
        }
    }

    private static Response ok(Object body) { return new Response(200, body); }
    private static Response created(Object body) { return new Response(201, body); }
    private static Response notAllowed() { return new Response(405, Map.of("error", "Method not allowed")); }
    private static Response error(int status, String msg) { return new Response(status, Map.of("error", String.valueOf(msg))); }
}
