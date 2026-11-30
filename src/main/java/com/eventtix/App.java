package com.eventtix;

import com.eventtix.domain.Booking;
import com.eventtix.domain.Entity;
import com.eventtix.domain.Event;
import com.eventtix.domain.PromoCode;
import com.eventtix.domain.Repository;
import com.eventtix.domain.Role;
import com.eventtix.domain.Ticket;
import com.eventtix.infra.ConsoleChannel;
import com.eventtix.infra.EnvConfig;
import com.eventtix.infra.FileAccountStore;
import com.eventtix.infra.FileRepository;
import com.eventtix.infra.GatewayPaymentAdapter;
import com.eventtix.infra.InMemoryRepository;
import com.eventtix.infra.LegacyPaymentGateway;
import com.eventtix.infra.OutboxChannel;
import com.eventtix.service.AccountStore;
import com.eventtix.service.ArenaVenueFactory;
import com.eventtix.service.AuditLogListener;
import com.eventtix.service.AuthService;
import com.eventtix.service.BestAvailableStrategy;
import com.eventtix.service.BookingOperations;
import com.eventtix.service.BookingService;
import com.eventtix.service.BuyNGetOneFreeDiscount;
import com.eventtix.service.CancelEventBookingsListener;
import com.eventtix.service.CsvSalesReport;
import com.eventtix.service.DeliveryChannel;
import com.eventtix.service.DemoData;
import com.eventtix.service.DiscountFactory;
import com.eventtix.service.EventOnSaleCheck;
import com.eventtix.service.EventOperations;
import com.eventtix.service.EventPublisher;
import com.eventtix.service.EventService;
import com.eventtix.service.FixedDiscount;
import com.eventtix.service.HallVenueFactory;
import com.eventtix.service.HtmlSalesReport;
import com.eventtix.service.MemoryAccountStore;
import com.eventtix.service.NotificationListener;
import com.eventtix.service.OpenHoldsCheck;
import com.eventtix.service.PercentDiscount;
import com.eventtix.service.PromoOperations;
import com.eventtix.service.PromoService;
import com.eventtix.service.ReportOperations;
import com.eventtix.service.ReportService;
import com.eventtix.service.SalesReport;
import com.eventtix.service.SeatCountCheck;
import com.eventtix.service.SeatExistsCheck;
import com.eventtix.service.SeatFreeCheck;
import com.eventtix.service.SecuredBookingService;
import com.eventtix.service.SecuredEventService;
import com.eventtix.service.SecuredPromoService;
import com.eventtix.service.SecuredReportService;
import com.eventtix.service.SecuredTicketService;
import com.eventtix.service.SessionContext;
import com.eventtix.service.TextSalesReport;
import com.eventtix.service.TheatreVenueFactory;
import com.eventtix.service.TicketOperations;
import com.eventtix.service.TicketService;
import com.eventtix.service.TimestampedChannel;
import com.eventtix.service.VenueFactory;
import com.eventtix.ui.ConsoleMenu;
import com.eventtix.web.Api;
import com.eventtix.web.WebServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

/**
 * Composition root: the only place that knows every concrete class and connects them.
 * Console: App [--storage=memory|file] [--data=data]
 * Website: App --web [--port=8080] [--storage=file] [--data=data]
 */
public final class App {
    private App() { }

    /** Everything the front ends need. */
    public record Services(EventOperations events, BookingOperations bookings, TicketOperations tickets, PromoOperations promos,
                           ReportOperations reports, SessionContext session, AuditLogListener audit, AuthService auth, Api api) { }

    public static void main(String[] args) throws IOException, InterruptedException {
        String storage = "memory";
        Path dataDir = Path.of("data");
        boolean web = false;
        int port = 8080;
        for (String a : args) {
            if (a.startsWith("--storage=")) storage = a.substring("--storage=".length());
            if (a.startsWith("--data=")) dataDir = Path.of(a.substring("--data=".length()));
            if (a.startsWith("--port=")) port = Integer.parseInt(a.substring("--port=".length()));
            if (a.equals("--web")) web = true;
        }
        EnvConfig cfg = EnvConfig.load(Path.of(".env"));
        if (web) {
            WebServer server = buildWeb(storage, dataDir, port, System.out, cfg);
            server.start();
            System.out.println("Event Ticketing is running (storage: " + storage + ")");
            System.out.println("Open  http://localhost:" + server.port() + "   (press Ctrl+C to stop)");
            Thread.currentThread().join();
        } else {
            build(storage, dataDir, System.in, System.out, cfg).run();
        }
    }

    public static ConsoleMenu build(String storage, Path dataDir, InputStream input, PrintStream out, EnvConfig cfg) {
        Services s = wire(storage, dataDir, out, cfg);
        return new ConsoleMenu(new Scanner(input), out, s.events(), s.bookings(), s.tickets(), s.promos(), s.session());
    }

    /** The website needs the administrator password from .env; it refuses to start without it. */
    public static WebServer buildWeb(String storage, Path dataDir, int port, PrintStream out, EnvConfig cfg) throws IOException {
        cfg.require("TIX_ADMIN_PASSWORD");
        return new WebServer(wire(storage, dataDir, out, cfg).api(), port);
    }

    public static Services wire(String storage, Path dataDir, PrintStream out, EnvConfig cfg) {
        return wire(storage, dataDir, out, cfg, Clock.systemUTC());
    }

    /** Same, with a chosen clock (tests use a clock they can move forward to check that holds expire). */
    public static Services wire(String storage, Path dataDir, PrintStream out, EnvConfig cfg, Clock clock) {
        boolean file = "file".equals(storage);
        if (!file && !"memory".equals(storage)) throw new IllegalArgumentException("Storage must be memory or file");

        // Repository (L14): the services only see the interface; memory or file is chosen here, in one place.
        Repository<Event> eventRepo = repo(file, dataDir, "events");
        Repository<Booking> bookingRepo = repo(file, dataDir, "bookings");
        Repository<Ticket> ticketRepo = repo(file, dataDir, "tickets");
        Repository<PromoCode> promoRepo = repo(file, dataDir, "promos");
        AccountStore accountStore = file ? new FileAccountStore(dataDir.resolve("accounts.bin")) : new MemoryAccountStore();

        // Bridge (L11) + Decorator (L4): what is said is separate from how it is delivered.
        DeliveryChannel channel = new TimestampedChannel(
                file ? new OutboxChannel(dataDir.resolve("outbox"), clock) : new ConsoleChannel(out), clock);

        // Factory Method (L3): add a venue layout = new VenueFactory subclass + one line here.
        Map<String, VenueFactory> layouts = new LinkedHashMap<>();
        layouts.put("hall", new HallVenueFactory());
        layouts.put("theatre", new TheatreVenueFactory());
        layouts.put("arena", new ArenaVenueFactory());
        // Strategy (L8): add a promo kind = new DiscountStrategy + one line here.
        Map<String, DiscountFactory> kinds = new LinkedHashMap<>();
        kinds.put("PERCENT", v -> new PercentDiscount(Math.toIntExact(v)));
        kinds.put("FIXED", FixedDiscount::new);
        kinds.put("BUY_N_GET_ONE", v -> new BuyNGetOneFreeDiscount(Math.toIntExact(v)));
        // Template Method (L6): add a report format = new SalesReport subclass + one line here.
        Map<String, SalesReport> formats = new LinkedHashMap<>();
        formats.put("csv", new CsvSalesReport());
        formats.put("text", new TextSalesReport());
        formats.put("html", new HtmlSalesReport());

        EventPublisher publisher = new EventPublisher();
        AuditLogListener audit = new AuditLogListener();
        publisher.subscribe(audit);

        SessionContext session = new SessionContext(Role.CUSTOMER, "guest");
        EventService eventService = new EventService(eventRepo, layouts, publisher, clock);
        TicketService ticketService = new TicketService(ticketRepo, publisher, clock);
        PromoService promoService = new PromoService(promoRepo, eventRepo, kinds, clock);
        // Chain of Responsibility (L12): add a booking rule = new BookingCheck subclass + one line here.
        BookingService bookingService = new BookingService(eventRepo, bookingRepo, ticketService, promoService,
                new GatewayPaymentAdapter(new LegacyPaymentGateway()), new BestAvailableStrategy(),
                new EventOnSaleCheck().then(new SeatCountCheck()).then(new SeatExistsCheck())
                        .then(new OpenHoldsCheck(3)).then(new SeatFreeCheck()),
                publisher, clock, Duration.ofMinutes(10));
        publisher.subscribe(new NotificationListener(channel, eventRepo, bookingRepo, ticketService, "organiser@eventtix.local"));
        publisher.subscribe(new CancelEventBookingsListener(bookingService));

        // Proxy (L11): every call from a front end goes through the permission check.
        EventOperations events = new SecuredEventService(eventService, session);
        BookingOperations bookings = new SecuredBookingService(bookingService, session);
        TicketOperations tickets = new SecuredTicketService(ticketService, session);
        PromoOperations promos = new SecuredPromoService(promoService, session);
        ReportOperations reports = new SecuredReportService(new ReportService(eventRepo, bookingRepo, formats), session);

        AuthService auth = new AuthService(clock, accountStore);
        // The owner's account always comes from .env, so nobody can lock the owner out.
        String adminPassword = cfg.get("TIX_ADMIN_PASSWORD");
        if (adminPassword != null) auth.addAccount("admin", adminPassword, Role.ADMIN);

        // Demo data is created as an administrator, then the session goes back to a customer.
        session.switchTo(Role.ADMIN, "admin");
        DemoData.seed(events, promos, clock);
        session.switchTo(Role.CUSTOMER, "guest");

        Api api = new Api(auth, events, bookings, tickets, promos, reports, session, audit, clock);
        return new Services(events, bookings, tickets, promos, reports, session, audit, auth, api);
    }

    private static <T extends Entity & Serializable> Repository<T> repo(boolean file, Path dir, String name) {
        if (!file) return new InMemoryRepository<>();
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create the data folder " + dir, e);
        }
        return new FileRepository<>(dir.resolve(name + ".bin"));
    }
}
