package com.eventtix.service;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.MutableClock;
import com.eventtix.domain.Booking;
import com.eventtix.domain.BookingState;
import com.eventtix.domain.Event;
import com.eventtix.domain.PromoCode;
import com.eventtix.domain.Seat;
import com.eventtix.domain.Repository;
import com.eventtix.domain.Ticket;
import com.eventtix.infra.InMemoryRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Integration challenge "extension point": a new payment type, a new promo kind, a new report format, a new venue layout, a new
 * delivery channel and a new booking rule are all added here by writing NEW classes only. No existing class is edited;
 * the only place that changes in a real program is the composition root (App), which chooses what to plug in.
 */
class ExtensionPointTest {
    // ---- six brand-new variants, written inside this test only ----
    static final class WalletPayment implements PaymentPort {
        final List<String> log = new ArrayList<>();
        @Override public PaymentResult charge(String customer, long amountCents, String cardToken) {
            log.add("charge " + customer + " " + amountCents);
            return "wallet-ok".equals(cardToken) ? PaymentResult.approved("WAL-1") : PaymentResult.declined("wallet is empty");
        }
        @Override public PaymentResult refund(String ref, long amountCents) { log.add("refund " + ref); return PaymentResult.approved("R-" + ref); }
    }

    static final class SaturdayNightPercent implements DiscountStrategy {
        @Override public long discountCents(List<Long> prices) { return prices.isEmpty() ? 0 : prices.get(0); }   // the first seat is free
    }

    static final class TsvReport extends SalesReport {
        @Override public String contentType() { return "text/tab-separated-values"; }
        @Override public String extension() { return "tsv"; }
        @Override protected void begin(StringBuilder out, Summary s) { }
        @Override protected void header(StringBuilder out) { out.append("booking\ttotal\n"); }
        @Override protected void row(StringBuilder out, Row r) { out.append(r.bookingId()).append('\t').append(r.totalCents()).append('\n'); }
        @Override protected void footer(StringBuilder out, Summary s) { out.append("revenue\t").append(s.revenueCents()); }
    }

    static final class BalconyVenue extends VenueFactory {
        @Override protected com.eventtix.domain.SeatGroup createVenue(String name) {
            com.eventtix.domain.SeatGroup g = new com.eventtix.domain.SeatGroup("bal", name);
            g.add(row("bal", 'A', 4, com.eventtix.domain.SeatCategory.VIP));
            return g;
        }
    }

    static final class NoLastSeatCheck extends BookingCheck {
        @Override protected void verify(BookingRequest r) {
            if (r.seatIds().stream().anyMatch(id -> id.endsWith("-4"))) throw new IllegalStateException("The last seat is kept for the organiser");
        }
    }

    // ---- a small wiring written by hand, like App does, but with the new variants ----
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-01T10:00:00Z"));
    private final Repository<Event> events = new InMemoryRepository<>();
    private final Repository<Booking> bookings = new InMemoryRepository<>();
    private final Repository<Ticket> tickets = new InMemoryRepository<>();
    private final Repository<PromoCode> promoRepo = new InMemoryRepository<>();
    private final EventPublisher publisher = new EventPublisher();
    private final WalletPayment wallet = new WalletPayment();
    private final List<String> inbox = new ArrayList<>();
    private final EventService eventService;
    private final PromoService promoService;
    private final BookingService bookingService;
    private final ReportService reportService;

    ExtensionPointTest() {
        Map<String, VenueFactory> layouts = new LinkedHashMap<>();
        layouts.put("hall", new HallVenueFactory());
        layouts.put("balcony", new BalconyVenue());                         // new layout
        eventService = new EventService(events, layouts, publisher, clock);
        Map<String, DiscountFactory> kinds = new LinkedHashMap<>();
        kinds.put("PERCENT", v -> new PercentDiscount(Math.toIntExact(v)));
        kinds.put("FIRST_FREE", v -> new SaturdayNightPercent());           // new promo kind
        promoService = new PromoService(promoRepo, events, kinds, clock);
        TicketService ticketService = new TicketService(tickets, publisher, clock);
        bookingService = new BookingService(events, bookings, ticketService, promoService, wallet, new CheapestSeatsStrategy(),
                new EventOnSaleCheck().then(new SeatCountCheck()).then(new SeatExistsCheck()).then(new NoLastSeatCheck()).then(new SeatFreeCheck()),   // new rule
                publisher, clock, Duration.ofMinutes(10));
        Map<String, SalesReport> formats = new LinkedHashMap<>();
        formats.put("csv", new CsvSalesReport());
        formats.put("tsv", new TsvReport());                                // new report format
        reportService = new ReportService(events, bookings, formats);
        // a new delivery channel (a list in memory) used through the existing Bridge and Observer
        DeliveryChannel channel = (to, subject, body) -> inbox.add(to + ": " + subject);
        publisher.subscribe(new NotificationListener(channel, events, bookings, ticketService, "boss"));
    }

    private Event balconyEvent() {
        return eventService.create(new EventSpec("Chamber music", "Small hall", "", clock.instant().plus(Duration.ofDays(5)), null, null, 2000, "balcony", 4));
    }

    @Test void aNewVenueLayoutNeedsOnlyANewFactory() {
        assertEquals(4, balconyEvent().seatMap().totalSeats());
    }

    @Test void aNewBookingRuleJoinsTheChain() {
        Event e = balconyEvent();
        List<Seat> seats = new ArrayList<>();
        e.seatMap().forEach(seats::add);
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> bookingService.hold("alice", e.id(), List.of(seats.get(3).id())));
        assertTrue(ex.getMessage().contains("organiser"));
        assertEquals(BookingState.HELD, bookingService.hold("alice", e.id(), List.of(seats.get(0).id())).state());
    }

    @Test void aNewPaymentTypeIsAnotherPaymentPort() {
        Event e = balconyEvent();
        Booking b = bookingService.holdBest("alice", e.id(), 2);
        assertThrows(IllegalStateException.class, () -> bookingService.pay(b.id(), "visa"));
        assertEquals(BookingState.PAID, bookingService.pay(b.id(), "wallet-ok").state());
        assertEquals(2, wallet.log.size());
    }

    @Test void aNewPromoKindIsAnotherStrategy() {
        Event e = balconyEvent();
        promoService.create("FREEFIRST", "FIRST_FREE", 1, null, null, 0, null);
        Booking b = bookingService.holdBest("alice", e.id(), 2);
        Booking priced = bookingService.applyPromo(b.id(), "FREEFIRST");
        assertEquals(priced.subtotalCents() / 2, priced.discountCents());
    }

    @Test void aNewReportFormatIsAnotherSubclass() {
        Event e = balconyEvent();
        Booking b = bookingService.holdBest("alice", e.id(), 1);
        bookingService.pay(b.id(), "wallet-ok");
        IssuedReport r = reportService.salesReport(e.id(), "tsv");
        assertTrue(r.filename().endsWith(".tsv"));
        assertTrue(r.content().startsWith("booking\ttotal\n"));
        assertTrue(r.content().contains(b.id()));
    }

    @Test void aNewChannelReceivesTheLetterThroughTheExistingBridge() {
        Event e = balconyEvent();
        Booking b = bookingService.holdBest("alice", e.id(), 1);
        bookingService.pay(b.id(), "wallet-ok");
        assertEquals(List.of("alice: Your tickets for Chamber music"), inbox);
    }
}
