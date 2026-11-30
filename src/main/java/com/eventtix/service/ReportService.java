package com.eventtix.service;

import com.eventtix.domain.Booking;
import com.eventtix.domain.BookingState;
import com.eventtix.domain.Event;
import com.eventtix.domain.Repository;
import com.eventtix.domain.SeatStatus;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Builds the sales report of an event in the chosen format (a {@link SalesReport} subclass). */
public class ReportService implements ReportOperations {
    private final Repository<Event> events;
    private final Repository<Booking> bookings;
    private final Map<String, SalesReport> formats;

    public ReportService(Repository<Event> events, Repository<Booking> bookings, Map<String, SalesReport> formats) {
        this.events = events;
        this.bookings = bookings;
        this.formats = Map.copyOf(formats);
    }

    @Override public synchronized IssuedReport salesReport(String eventId, String format) {
        SalesReport report = formats.get(format == null ? "" : format.trim().toLowerCase());
        if (report == null) throw new IllegalArgumentException("Unknown format " + format + ". Choose one of " + formats());
        Event event = events.findById(eventId == null ? "" : eventId).orElseThrow(() -> new NotFoundException("No event " + eventId));
        List<Booking> list = bookings.findAll().stream().filter(b -> b.eventId().equals(eventId))
                .sorted(Comparator.comparing(Booking::createdAt)).toList();
        List<SalesReport.Row> rows = list.stream().map(b -> new SalesReport.Row(b.id(), b.customer(),
                String.join(" ", b.seatIds().stream().map(id -> event.seat(id).map(s -> s.name()).orElse(id)).toList()),
                b.promoCode(), b.totalCents(), b.state().name())).toList();
        long revenue = list.stream().filter(b -> b.state() == BookingState.PAID).mapToLong(Booking::totalCents).sum();
        long discounts = list.stream().filter(b -> b.state() == BookingState.PAID).mapToLong(Booking::discountCents).sum();
        int paid = (int) list.stream().filter(b -> b.state() == BookingState.PAID).count();
        SalesReport.Summary summary = new SalesReport.Summary(event.name(), event.venue(), event.seatMap().totalSeats(),
                event.seatMap().count(SeatStatus.SOLD), event.seatMap().count(SeatStatus.HELD), revenue, discounts, paid);
        String content = report.render(summary, rows);
        return new IssuedReport("sales-" + event.id() + "." + report.extension(), report.contentType(), content);
    }

    @Override public List<String> formats() { return List.copyOf(new TreeSet<>(formats.keySet())); }
}
