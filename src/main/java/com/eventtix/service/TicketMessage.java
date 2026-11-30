package com.eventtix.service;

/**
 * Abstraction side of the Bridge (L11). A message knows what it says; a {@link DeliveryChannel} knows how it is
 * delivered. The two vary independently: 3 messages x 2 channels needs 5 classes, not 6, and a new channel
 * (SMS) works with every message at once.
 */
public abstract class TicketMessage {
    private final DeliveryChannel channel;

    protected TicketMessage(DeliveryChannel channel) { this.channel = channel; }

    public abstract String subject();
    public abstract String body();

    public final void sendTo(String recipient) { channel.deliver(recipient, subject(), body()); }
}
