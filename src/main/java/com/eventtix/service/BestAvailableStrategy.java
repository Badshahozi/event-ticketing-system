package com.eventtix.service;

import com.eventtix.domain.Event;
import com.eventtix.domain.Seat;
import com.eventtix.domain.SeatGroup;
import com.eventtix.domain.SeatMapNode;
import com.eventtix.domain.SeatStatus;

import java.util.ArrayList;
import java.util.List;

/** The first row (from the front) that has {@code count} free seats side by side, nearest to the middle. Otherwise any free seats. */
public class BestAvailableStrategy implements SeatSelectionStrategy {
    @Override public List<Seat> choose(Event event, int count) {
        if (count < 1) throw new IllegalArgumentException("Choose at least one seat");
        for (SeatGroup row : event.seatMap().rows()) {
            List<Seat> seats = new ArrayList<>();
            for (SeatMapNode n : row.children()) if (n instanceof Seat s) seats.add(s);
            List<Seat> block = bestBlock(seats, count);
            if (block != null) return block;
        }
        List<Seat> any = new ArrayList<>();
        for (Seat s : event.seatMap()) {
            if (s.status() == SeatStatus.AVAILABLE) any.add(s);
            if (any.size() == count) return any;
        }
        throw new IllegalStateException("Only " + any.size() + " seats are left");
    }

    /** The block of {@code count} free neighbours with its centre closest to the centre of the row, or null. */
    private static List<Seat> bestBlock(List<Seat> row, int count) {
        List<Seat> best = null;
        double bestDistance = Double.MAX_VALUE;
        double middle = (row.size() - 1) / 2.0;
        for (int start = 0; start + count <= row.size(); start++) {
            boolean free = true;
            for (int i = start; i < start + count; i++) if (row.get(i).status() != SeatStatus.AVAILABLE) { free = false; break; }
            if (!free) continue;
            double distance = Math.abs(start + (count - 1) / 2.0 - middle);
            if (distance < bestDistance) { bestDistance = distance; best = new ArrayList<>(row.subList(start, start + count)); }
        }
        return best;
    }
}
