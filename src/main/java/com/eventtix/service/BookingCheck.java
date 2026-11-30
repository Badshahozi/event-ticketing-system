package com.eventtix.service;

/**
 * Chain of Responsibility (L12): each check looks at the request, refuses it with a clear message or passes it on.
 * The order is decided where the chain is built (the composition root), and a new rule is a new class.
 */
public abstract class BookingCheck {
    private BookingCheck next;

    /** Appends a check at the end of the chain and returns the head, so calls can be chained: a.then(b).then(c). */
    public BookingCheck then(BookingCheck following) {
        if (next == null) next = following; else next.then(following);
        return this;
    }

    public final void check(BookingRequest request) {
        verify(request);
        if (next != null) next.check(request);
    }

    /** Throws when the request breaks this rule. */
    protected abstract void verify(BookingRequest request);
}
