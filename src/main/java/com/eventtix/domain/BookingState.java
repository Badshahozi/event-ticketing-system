package com.eventtix.domain;

/**
 * State pattern (L8): what a booking may do depends on its state, and each state says it itself.
 * HELD -> PAID -> CANCELLED (refund), HELD -> CANCELLED, HELD -> EXPIRED. CANCELLED and EXPIRED are final.
 * Using an enum keeps the states serialisable as single instances.
 */
public enum BookingState {
    HELD {
        @Override public BookingState pay() { return PAID; }
        @Override public BookingState cancel() { return CANCELLED; }
        @Override public BookingState expire() { return EXPIRED; }
    },
    PAID {
        @Override public BookingState pay() { throw refuse("paid again"); }
        @Override public BookingState cancel() { return CANCELLED; }
        @Override public BookingState expire() { throw refuse("expired"); }
    },
    CANCELLED {
        @Override public BookingState pay() { throw refuse("paid"); }
        @Override public BookingState cancel() { throw refuse("cancelled again"); }
        @Override public BookingState expire() { throw refuse("expired"); }
    },
    EXPIRED {
        @Override public BookingState pay() { throw new IllegalStateException("The hold has expired and the seats were released. Choose the seats again."); }
        @Override public BookingState cancel() { throw refuse("cancelled"); }
        @Override public BookingState expire() { throw refuse("expired again"); }
    };

    public abstract BookingState pay();
    public abstract BookingState cancel();
    public abstract BookingState expire();

    /** HELD and PAID bookings still own seats. */
    public boolean isActive() { return this == HELD || this == PAID; }

    IllegalStateException refuse(String action) {
        return new IllegalStateException("A booking that is " + name() + " cannot be " + action);
    }
}
