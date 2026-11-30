package com.eventtix.service;

import java.util.List;

public class CsvSalesReport extends SalesReport {
    @Override public String contentType() { return "text/csv"; }
    @Override public String extension() { return "csv"; }

    @Override protected void begin(StringBuilder out, Summary s) { }

    @Override protected void header(StringBuilder out) {
        out.append(Csv.row(List.of("booking", "customer", "seats", "promo", "total", "state"))).append("\r\n");
    }

    @Override protected void row(StringBuilder out, Row r) {
        out.append(Csv.row(List.of(r.bookingId(), r.customer(), r.seats(), r.promo() == null ? "" : r.promo(),
                Money.format(r.totalCents()), r.state()))).append("\r\n");
    }

    @Override protected void footer(StringBuilder out, Summary s) {
        out.append(Csv.row(List.of("TOTAL", s.paidBookings() + " paid bookings", s.soldSeats() + " seats sold",
                "discounts " + Money.format(s.discountCents()), Money.format(s.revenueCents()), ""))).append("\r\n");
    }
}
