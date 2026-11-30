package com.eventtix.service;

import com.eventtix.domain.Event;
import com.eventtix.domain.EventType;
import com.eventtix.domain.Repository;
import com.eventtix.domain.TixEvent;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Creates and cancels events. The seat map comes from the {@link VenueFactory} of the chosen layout. */
public class EventService implements EventOperations {
    private final Repository<Event> events;
    private final Map<String, VenueFactory> layouts;
    private final EventPublisher publisher;
    private final Clock clock;

    public EventService(Repository<Event> events, Map<String, VenueFactory> layouts, EventPublisher publisher, Clock clock) {
        this.events = events;
        this.layouts = Map.copyOf(layouts);
        this.publisher = publisher;
        this.clock = clock;
    }

    @Override public synchronized Event create(EventSpec spec) {
        String layout = spec.layout() == null ? "" : spec.layout().trim().toLowerCase();
        VenueFactory factory = layouts.get(layout);
        if (factory == null) throw new IllegalArgumentException("Unknown layout " + spec.layout() + ". Choose one of " + layouts());
        if (spec.startsAt() != null && !spec.startsAt().isAfter(clock.instant())) throw new IllegalArgumentException("The event must start in the future");
        Event event = Event.builder(Ids.next("EVT"))
                .name(spec.name()).venue(spec.venue()).description(spec.description())
                .startsAt(spec.startsAt()).saleOpensAt(spec.saleOpensAt()).saleClosesAt(spec.saleClosesAt())
                .basePriceCents(spec.basePriceCents())
                .maxSeatsPerOrder(spec.maxSeatsPerOrder() == 0 ? 6 : spec.maxSeatsPerOrder())
                .seatMap(factory.create(spec.venue() == null ? "" : spec.venue().trim()))
                .build();
        events.save(event);
        publisher.publish(new TixEvent(EventType.EVENT_CREATED, event.id(), null, null, event.name(), clock.instant()));
        return event;
    }

    @Override public synchronized List<Event> list() {
        return events.findAll().stream().sorted(Comparator.comparing(Event::startsAt).thenComparing(Event::id)).toList();
    }

    @Override public synchronized Event get(String id) {
        return events.findById(id == null ? "" : id).orElseThrow(() -> new NotFoundException("No event " + id));
    }

    /** Cancels the event. The listeners then cancel and refund its bookings (see CancelEventBookingsListener). */
    @Override public synchronized Event cancel(String id) {
        Event event = get(id);
        if (event.isCancelled()) throw new IllegalStateException("This event is already cancelled");
        event.cancel();
        events.save(event);
        publisher.publish(new TixEvent(EventType.EVENT_CANCELLED, event.id(), null, null, event.name(), clock.instant()));
        return get(id);
    }

    @Override public List<String> layouts() { return List.copyOf(new TreeSet<>(layouts.keySet())); }
}
