package com.eventtix.service;

public class HtmlSalesReport extends SalesReport {
    @Override public String contentType() { return "text/html"; }
    @Override public String extension() { return "html"; }

    @Override protected void begin(StringBuilder out, Summary s) {
        out.append("<!doctype html><html><head><meta charset=\"utf-8\"><title>Sales report</title></head><body>\n");
        out.append("<h1>").append(esc(s.eventName())).append("</h1>\n<p>").append(esc(s.venue())).append(": ")
                .append(s.soldSeats()).append(" sold, ").append(s.heldSeats()).append(" held, ").append(s.totalSeats()).append(" seats in total</p>\n");
        out.append("<table border=\"1\" cellpadding=\"4\">\n");
    }

    @Override protected void header(StringBuilder out) {
        out.append("<tr><th>Booking</th><th>Customer</th><th>Seats</th><th>Promo</th><th>Total</th><th>State</th></tr>\n");
    }

    @Override protected void row(StringBuilder out, Row r) {
        out.append("<tr><td>").append(esc(r.bookingId())).append("</td><td>").append(esc(r.customer())).append("</td><td>")
                .append(esc(r.seats())).append("</td><td>").append(esc(r.promo() == null ? "" : r.promo())).append("</td><td>")
                .append(Money.format(r.totalCents())).append("</td><td>").append(esc(r.state())).append("</td></tr>\n");
    }

    @Override protected void footer(StringBuilder out, Summary s) {
        out.append("<tr><td colspan=\"4\"><b>").append(s.paidBookings()).append(" paid bookings, discounts ")
                .append(Money.format(s.discountCents())).append("</b></td><td colspan=\"2\"><b>").append(Money.format(s.revenueCents())).append("</b></td></tr>\n");
    }

    @Override protected void end(StringBuilder out) { out.append("</table></body></html>\n"); }

    static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
