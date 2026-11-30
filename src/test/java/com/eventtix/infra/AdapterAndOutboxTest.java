package com.eventtix.infra;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.service.PaymentPort;
import com.eventtix.service.PaymentResult;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Adapter (L4): the legacy gateway (euros as double, answers as text) is hidden behind the PaymentPort. */
class AdapterAndOutboxTest {
    @TempDir Path tmp;
    private final PaymentPort pay = new GatewayPaymentAdapter(new LegacyPaymentGateway());

    @Test void anApprovedCardGivesAReference() {
        PaymentResult r = pay.charge("alice", 2599, "tok_visa");
        assertTrue(r.ok());
        assertTrue(r.reference().startsWith("PAY-"));
    }

    @Test void declinedCardsGiveAReason() {
        assertFalse(pay.charge("alice", 100, "tok_declined").ok());
        assertEquals("insufficient funds", pay.charge("alice", 100, "tok_broke").message());
        assertEquals("unknown card", pay.charge("alice", 100, "whatever").message());
    }

    @Test void aMissingCardIsDeclinedWithoutCallingTheGateway() {
        assertFalse(pay.charge("alice", 100, null).ok());
        assertFalse(pay.charge("alice", 100, " ").ok());
    }

    @Test void aCrashInsideTheGatewayBecomesAFriendlyRefusal() {
        PaymentResult r = pay.charge("alice", 100, "tok_error");
        assertFalse(r.ok());
        assertFalse(r.message().contains("Exception"));
    }

    @Test void aPaymentCanBeRefundedByItsReference() {
        String ref = pay.charge("alice", 500, "tok_visa").reference();
        assertTrue(pay.refund(ref, 500).ok());
        assertFalse(pay.refund("unknown", 500).ok());
        assertFalse(pay.refund(null, 500).ok());
    }

    @Test void theOutboxWritesOneFilePerMessageAndNeverUsesTheRecipientAsAPath() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        OutboxChannel outbox = new OutboxChannel(tmp.resolve("outbox"), clock);
        outbox.deliver("../../evil", "Hello", "Body");
        outbox.deliver("alice", "Again", "More");
        try (var files = Files.list(tmp.resolve("outbox"))) {
            List<Path> list = files.toList();
            assertEquals(2, list.size());
            for (Path p : list) assertEquals(tmp.resolve("outbox"), p.getParent());
            assertTrue(list.stream().anyMatch(p -> Files.exists(p) && p.getFileName().toString().endsWith("-alice.txt")));
        }
    }

    @Test void theConsoleChannelPrintsTheMessage() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        new ConsoleChannel(new PrintStream(bytes, true, StandardCharsets.UTF_8)).deliver("alice", "Hi", "Body");
        String out = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(out.contains("alice") && out.contains("Hi") && out.contains("Body"));
    }

    @Test void envConfigReadsKeyValueLinesAndIgnoresCommentsAndQuotes() throws Exception {
        Path env = tmp.resolve(".env");
        Files.writeString(env, "# comment\nTIX_ADMIN_PASSWORD=\"secret value\"\n\nOTHER=1\nBROKEN\n");
        EnvConfig cfg = EnvConfig.load(env);
        assertEquals("secret value", cfg.get("TIX_ADMIN_PASSWORD"));
        assertEquals("1", cfg.get("OTHER"));
        assertNull(cfg.get("BROKEN"));
        assertNull(cfg.get("MISSING"));
        assertThrows(IllegalStateException.class, () -> cfg.require("MISSING"));
    }

    @Test void aMissingEnvFileIsNotAnErrorButRequiredKeysAre() {
        EnvConfig cfg = EnvConfig.load(tmp.resolve("nope"));
        assertThrows(IllegalStateException.class, () -> cfg.require("TIX_ADMIN_PASSWORD"));
        assertEquals("x", EnvConfig.of(Map.of("A", "x")).get("A"));
    }
}
