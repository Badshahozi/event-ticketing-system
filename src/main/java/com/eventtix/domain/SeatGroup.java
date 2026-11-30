package com.eventtix.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

/** Composite of the seat map: a venue holds sections, a section holds rows, a row holds seats. */
public final class SeatGroup implements SeatMapNode {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String name;
    private final List<SeatMapNode> children = new ArrayList<>();

    public SeatGroup(String id, String name) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("A group needs an id");
        this.id = id;
        this.name = name;
    }

    @Override public String id() { return id; }
    @Override public String name() { return name; }

    public SeatGroup add(SeatMapNode child) {
        if (child == null) throw new IllegalArgumentException("Cannot add nothing to a seat group");
        children.add(child);
        return this;
    }

    public List<SeatMapNode> children() { return Collections.unmodifiableList(children); }

    @Override public int totalSeats() { return children.stream().mapToInt(SeatMapNode::totalSeats).sum(); }
    @Override public int count(SeatStatus status) { return children.stream().mapToInt(c -> c.count(status)).sum(); }

    @Override public Optional<Seat> findSeat(String seatId) {
        for (SeatMapNode c : children) {
            Optional<Seat> found = c.findSeat(seatId);
            if (found.isPresent()) return found;
        }
        return Optional.empty();
    }

    /** The groups that hold seats directly (the rows), in order. */
    public List<SeatGroup> rows() {
        List<SeatGroup> rows = new ArrayList<>();
        collectRows(this, rows);
        return rows;
    }

    private static void collectRows(SeatGroup g, List<SeatGroup> rows) {
        boolean hasSeats = g.children.stream().anyMatch(c -> c instanceof Seat);
        if (hasSeats) rows.add(g);
        for (SeatMapNode c : g.children) if (c instanceof SeatGroup sub) collectRows(sub, rows);
    }

    @Override public Iterator<Seat> iterator() { return new SeatIterator(this); }
}
