package com.eventtix.domain;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Iterator pattern (L6): walks the seat tree depth-first, one seat at a time, without building a list
 * and without exposing how the groups are stored. Callers just write {@code for (Seat s : venue)}.
 */
final class SeatIterator implements Iterator<Seat> {
    private final Deque<Iterator<SeatMapNode>> stack = new ArrayDeque<>();
    private Seat next;

    SeatIterator(SeatGroup root) {
        stack.push(root.children().iterator());
        advance();
    }

    private void advance() {
        next = null;
        while (!stack.isEmpty()) {
            Iterator<SeatMapNode> top = stack.peek();
            if (!top.hasNext()) { stack.pop(); continue; }
            SeatMapNode node = top.next();
            if (node instanceof Seat s) { next = s; return; }
            stack.push(((SeatGroup) node).children().iterator());
        }
    }

    @Override public boolean hasNext() { return next != null; }

    @Override public Seat next() {
        if (next == null) throw new NoSuchElementException();
        Seat result = next;
        advance();
        return result;
    }
}
