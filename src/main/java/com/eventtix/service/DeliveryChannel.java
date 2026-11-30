package com.eventtix.service;

/** Implementor side of the Bridge (L11): how a message is delivered (console, outbox file, e-mail...). */
public interface DeliveryChannel {
    void deliver(String recipient, String subject, String body);
}
