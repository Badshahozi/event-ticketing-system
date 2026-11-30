package com.eventtix.ui;

import com.eventtix.domain.Booking;
import com.eventtix.domain.Event;
import com.eventtix.domain.Role;
import com.eventtix.domain.SeatStatus;
import com.eventtix.domain.Ticket;
import com.eventtix.service.BookingOperations;
import com.eventtix.service.EventOperations;
import com.eventtix.service.Money;
import com.eventtix.service.PromoOperations;
import com.eventtix.service.SessionContext;
import com.eventtix.service.TicketOperations;

import java.io.PrintStream;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/** Small text menu for demos and tests. It only calls the (protected) service interfaces, like the website does. */
public class ConsoleMenu {
    private final Scanner in;
    private final PrintStream out;
    private final EventOperations events;
    private final BookingOperations bookings;
    private final TicketOperations tickets;
    private final PromoOperations promos;
    private final SessionContext session;
    private String customer = "guest";
    private String lastBooking;

    public ConsoleMenu(Scanner in, PrintStream out, EventOperations events, BookingOperations bookings,
                       TicketOperations tickets, PromoOperations promos, SessionContext session) {
        this.in = in;
        this.out = out;
        this.events = events;
        this.bookings = bookings;
        this.tickets = tickets;
        this.promos = promos;
        this.session = session;
    }

    public void run() {
        out.println("=== Event Ticketing ===");
        try {
            while (true) {
                out.println();
                out.println("Role: " + session.role() + " (" + session.username() + ")");
                out.println("1) List events   2) Book best seats   3) Pay a booking   4) My tickets   5) Check in a ticket");
                out.println("6) Switch role   0) Exit");
                String choice = ask("> ");
                try {
                    switch (choice) {
                        case "1" -> listEvents();
                        case "2" -> bookBest();
                        case "3" -> pay();
                        case "4" -> myTickets();
                        case "5" -> checkIn();
                        case "6" -> switchRole();
                        case "0" -> { out.println("Goodbye."); return; }
                        default -> out.println("Please choose a number from the menu.");
                    }
                } catch (RuntimeException e) {
                    out.println("Error: " + e.getMessage());
                }
            }
        } catch (NoSuchElementException endOfInput) {
            out.println("Goodbye.");
        }
    }

    private String ask(String prompt) {
        out.print(prompt);
        out.flush();
        return in.nextLine().trim();
    }

    private void listEvents() {
        List<Event> all = events.list();
        if (all.isEmpty()) out.println("No events yet.");
        int n = 0;
        for (Event e : all) {
            out.printf("[%d] %s  %s @ %s  from %s  free seats: %d/%d%s%n", ++n, e.id(), e.name(), e.venue(), Money.format(e.basePriceCents()),
                    e.seatMap().count(SeatStatus.AVAILABLE), e.seatMap().totalSeats(), e.isCancelled() ? "  [CANCELLED]" : "");
        }
    }

    private void bookBest() {
        String eventId = eventIdFrom(ask("Event number or id: "));
        int count = Integer.parseInt(ask("How many seats: "));
        Booking b = bookings.holdBest(customer, eventId, count);
        out.println("Held " + b.seatIds() + " in booking " + b.id() + " until " + b.hold().expiresAt());
        String code = ask("Promo code (Enter for none): ");
        if (!code.isEmpty()) b = bookings.applyPromo(b.id(), code);
        lastBooking = b.id();
        out.println("Total to pay: " + Money.format(b.totalCents()));
    }

    /** The list shows numbers 1, 2, 3...; typing one of them is easier than typing the whole id. */
    private String eventIdFrom(String input) {
        if (input.matches("\\d{1,3}")) {
            List<Event> all = events.list();
            int n = Integer.parseInt(input);
            if (n >= 1 && n <= all.size()) return all.get(n - 1).id();
        }
        return input;
    }

    private void pay() {
        String id = ask("Booking id (Enter for the last one): ");
        if (id.isEmpty() && lastBooking != null) id = lastBooking;
        String token = ask("Card token (try tok_visa): ");
        Booking b = bookings.pay(id, token);
        out.println("Booking " + b.id() + " is " + b.state());
    }

    private void myTickets() {
        List<Ticket> mine = tickets.mine(customer);
        if (mine.isEmpty()) out.println("You have no tickets.");
        for (Ticket t : mine) out.println(t.code() + "  seat " + t.seatId() + (t.isVoided() ? "  VOIDED" : t.isUsed() ? "  USED" : "  valid"));
    }

    private void checkIn() {
        Role previous = session.role();
        String previousUser = session.username();
        session.switchTo(Role.STAFF, "gate");
        try {
            Ticket t = tickets.checkIn(ask("Ticket code: "));
            out.println("Checked in " + t.code());
        } finally {
            session.switchTo(previous, previousUser);
        }
    }

    private void switchRole() {
        String r = ask("Role (customer/staff/admin): ").toUpperCase();
        Role role = Role.valueOf(r);
        customer = role == Role.CUSTOMER ? "guest" : role.name().toLowerCase();
        session.switchTo(role, customer);
        out.println("You are now " + role + ".");
    }
}
