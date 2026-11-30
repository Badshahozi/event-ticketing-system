package com.eventtix.ui;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.App;
import com.eventtix.infra.EnvConfig;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Drives the console menu with typed input, like a person would. */
class ConsoleMenuTest {
    private String run(String input) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        App.build("memory", Path.of("unused"), new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)), out,
                EnvConfig.of(Map.of("TIX_ADMIN_PASSWORD", "AdminPass123!"))).run();
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @Test void listsTheDemoEventsAndSaysGoodbye() {
        String out = run("1\n0\n");
        assertTrue(out.contains("Hamlet") && out.contains("Spring Jazz Night") && out.contains("Rock Arena Tour"));
        assertTrue(out.contains("Goodbye"));
    }

    @Test void aCustomerCanBookPayAndSeeTheTickets() {
        // event 2 is the jazz night; 2 best seats; no promo; pay the last booking with the test card; then list the tickets
        String out = run("2\n2\n2\n\n3\n\ntok_visa\n4\n0\n");
        assertTrue(out.contains("Total to pay: 120.00"));
        assertTrue(out.contains("is PAID"));
        assertEquals(2, out.lines().filter(l -> l.contains("TKT-") && l.contains("  seat ")).count());
    }

    @Test void aDeclinedCardIsExplained() {
        String out = run("2\n2\n1\n\n3\n\ntok_declined\n0\n");
        assertTrue(out.contains("Error: Payment declined"));
    }

    @Test void mistakesAreExplainedAndTheMenuKeepsRunning() {
        String out = run("2\nEVT-nothing\n1\n\n3\nBK-none\ntok_visa\nx\n1\n0\n");
        assertTrue(out.contains("Error:"));
        assertTrue(out.contains("Please choose a number from the menu."));
        assertTrue(out.contains("Hamlet"), "still working after the errors");
    }

    @Test void anAdministratorCanBeChosenAndTheEndOfInputEndsPolitely() {
        String out = run("6\nadmin\n");
        assertTrue(out.contains("You are now ADMIN."));
        assertTrue(out.contains("Goodbye"));
    }

    @Test void theGateCheckInNeedsAKnownCode() {
        String out = run("5\nTKT-NOTREAL\n0\n");
        assertTrue(out.contains("Error:"));
    }
}
