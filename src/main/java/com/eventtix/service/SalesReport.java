package com.eventtix.service;

import java.util.List;

/**
 * Template Method (L6): {@link #render} fixes the order (begin, header, one row per booking, footer, end) and the
 * three formats only fill in how each part looks. A new format is a new subclass.
 */
public abstract class SalesReport {
    public record Row(String bookingId, String customer, String seats, String promo, long totalCents, String state) { }

    public record Summary(String eventName, String venue, int totalSeats, int soldSeats, int heldSeats,
                          long revenueCents, long discountCents, int paidBookings) { }

    public final String render(Summary summary, List<Row> rows) {
        StringBuilder out = new StringBuilder();
        begin(out, summary);
        header(out);
        for (Row r : rows) row(out, r);
        footer(out, summary);
        end(out);
        return out.toString();
    }

    public abstract String contentType();
    public abstract String extension();

    protected abstract void begin(StringBuilder out, Summary s);
    protected abstract void header(StringBuilder out);
    protected abstract void row(StringBuilder out, Row r);
    protected abstract void footer(StringBuilder out, Summary s);
    /** Optional last step. */
    protected void end(StringBuilder out) { }
}
