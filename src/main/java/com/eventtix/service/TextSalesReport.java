package com.eventtix.service;

public class TextSalesReport extends SalesReport {
    @Override public String contentType() { return "text/plain"; }
    @Override public String extension() { return "txt"; }

    @Override protected void begin(StringBuilder out, Summary s) {
        out.append("Sales report: ").append(s.eventName()).append(" (").append(s.venue()).append(")\n");
        out.append("Seats: ").append(s.soldSeats()).append(" sold, ").append(s.heldSeats()).append(" held, ")
                .append(s.totalSeats() - s.soldSeats() - s.heldSeats()).append(" free of ").append(s.totalSeats()).append("\n\n");
    }

    @Override protected void header(StringBuilder out) {
        out.append(String.format("%-11s %-14s %-24s %-10s %9s  %s%n", "BOOKING", "CUSTOMER", "SEATS", "PROMO", "TOTAL", "STATE"));
    }

    @Override protected void row(StringBuilder out, Row r) {
        out.append(String.format("%-11s %-14s %-24s %-10s %9s  %s%n", r.bookingId(), r.customer(), cut(r.seats(), 24),
                r.promo() == null ? "-" : r.promo(), Money.format(r.totalCents()), r.state()));
    }

    @Override protected void footer(StringBuilder out, Summary s) {
        out.append("\nPaid bookings: ").append(s.paidBookings()).append("   Discounts: ").append(Money.format(s.discountCents()))
                .append("   Revenue: ").append(Money.format(s.revenueCents())).append("\n");
    }

    private static String cut(String text, int max) { return text.length() <= max ? text : text.substring(0, max - 1) + "~"; }
}
