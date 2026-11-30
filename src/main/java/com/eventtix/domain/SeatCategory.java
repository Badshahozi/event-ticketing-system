package com.eventtix.domain;

/** The price of a seat is the event's base price times {@code percent}/100. */
public enum SeatCategory {
    STANDARD(100), VIP(200), ACCESSIBLE(100);

    private final int percent;

    SeatCategory(int percent) { this.percent = percent; }

    public int percent() { return percent; }
}
