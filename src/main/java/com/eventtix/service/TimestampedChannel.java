package com.eventtix.service;

import java.time.Clock;

/** Decorator (L4): adds the time of sending to any channel without changing the channel. */
public class TimestampedChannel implements DeliveryChannel {
    private final DeliveryChannel inner;
    private final Clock clock;

    public TimestampedChannel(DeliveryChannel inner, Clock clock) {
        this.inner = inner;
        this.clock = clock;
    }

    @Override public void deliver(String recipient, String subject, String body) {
        inner.deliver(recipient, subject, "Sent at " + clock.instant() + "\n" + body);
    }
}
