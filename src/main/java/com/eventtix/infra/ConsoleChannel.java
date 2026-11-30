package com.eventtix.infra;

import com.eventtix.service.DeliveryChannel;

import java.io.PrintStream;

/** Delivers a message by printing it. The simplest implementor of the Bridge. */
public class ConsoleChannel implements DeliveryChannel {
    private final PrintStream out;

    public ConsoleChannel(PrintStream out) { this.out = out; }

    @Override public void deliver(String recipient, String subject, String body) {
        out.println("--- message to " + recipient + " ---");
        out.println("Subject: " + subject);
        out.println(body);
        out.println("---");
    }
}
