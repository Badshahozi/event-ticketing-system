package com.eventtix.service;

/** Money is kept in cents (a long). This turns it into text like 12.50. */
public final class Money {
    private Money() { }

    public static String format(long cents) {
        long abs = Math.abs(cents);
        return (cents < 0 ? "-" : "") + abs / 100 + "." + String.format("%02d", abs % 100);
    }
}
