package com.eventtix.infra;

import com.eventtix.service.DeliveryChannel;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;

/** Delivers a message by writing a text file in an outbox folder (stands in for e-mail; a real mail channel is one more class). */
public class OutboxChannel implements DeliveryChannel {
    private final Path folder;
    private final Clock clock;
    private long counter;

    public OutboxChannel(Path folder, Clock clock) {
        this.folder = folder;
        this.clock = clock;
    }

    @Override public synchronized void deliver(String recipient, String subject, String body) {
        try {
            Files.createDirectories(folder);
            String safe = recipient.replaceAll("[^A-Za-z0-9._-]", "_");       // the recipient never becomes a path
            Path file = folder.resolve(clock.millis() + "-" + (++counter) + "-" + safe + ".txt");
            Files.writeString(file, "To: " + recipient + "\nSubject: " + subject + "\n\n" + body + "\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
