package com.eventtix;

import com.eventtix.domain.Event;
import com.eventtix.domain.Role;
import com.eventtix.infra.EnvConfig;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;

/** The whole application wired in memory (or in files), with a moving clock and the demo data. Shared by many tests. */
public final class World {
    public static final String ADMIN_PASSWORD = "AdminPass123!";
    public final MutableClock clock = new MutableClock(Instant.parse("2026-12-01T10:00:00Z"));
    public final ByteArrayOutputStream console = new ByteArrayOutputStream();
    public final App.Services s;

    public World() { this("memory", Path.of("unused")); }

    public World(String storage, Path dir) {
        s = App.wire(storage, dir, new PrintStream(console, true, StandardCharsets.UTF_8),
                EnvConfig.of(Map.of("TIX_ADMIN_PASSWORD", ADMIN_PASSWORD)), clock);
    }

    public String output() { return console.toString(StandardCharsets.UTF_8); }

    public void as(Role role, String user) { s.session().switchTo(role, user); }

    /** The seeded event with this name. */
    public Event event(String name) {
        Role role = s.session().role();
        String user = s.session().username();
        as(Role.CUSTOMER, "reader");
        try {
            return s.events().list().stream().filter(e -> e.name().equals(name)).findFirst().orElseThrow();
        } finally {
            as(role, user);   // looking something up must not change who is signed in
        }
    }

    public String jazz() { return event("Spring Jazz Night").id(); }
}
