package com.eventtix.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class TicketAndPromoTest {
    private final Instant now = Instant.parse("2026-12-01T10:00:00Z");

    @Test void aTicketWorksOnceAtTheGate() {
        Ticket t = new Ticket("TKT-ABC", "BK-1", "EVT-1", "s1", "alice", now);
        assertFalse(t.isUsed());
        t.checkIn(now.plusSeconds(60));
        assertTrue(t.isUsed());
        assertEquals(now.plusSeconds(60), t.usedAt());
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> t.checkIn(now.plusSeconds(120)));
        assertTrue(e.getMessage().contains("already used"));
    }

    @Test void aVoidedTicketIsRefusedAtTheGate() {
        Ticket t = new Ticket("TKT-ABC", "BK-1", "EVT-1", "s1", "alice", now);
        t.voidTicket();
        assertTrue(t.isVoided());
        assertThrows(IllegalStateException.class, () -> t.checkIn(now));
    }

    @Test void promoCodesAreUpperCaseAndValidated() {
        PromoCode p = new PromoCode("save10", "percent", 10, null, null, 0, null);
        assertEquals("SAVE10", p.code());
        assertEquals("SAVE10", p.id());
        assertEquals("PERCENT", p.kind());
        assertThrows(IllegalArgumentException.class, () -> new PromoCode("", "PERCENT", 10, null, null, 0, null));
        assertThrows(IllegalArgumentException.class, () -> new PromoCode("A B", "PERCENT", 10, null, null, 0, null));
        assertThrows(IllegalArgumentException.class, () -> new PromoCode("OKAY", "PERCENT", 10, null, null, -1, null));
        assertThrows(IllegalArgumentException.class, () -> new PromoCode("OKAY", "PERCENT", 10, now, now.minusSeconds(1), 0, null));
    }

    @Test void promoDatesAndUsesAreChecked() {
        PromoCode p = new PromoCode("LIMITED", "FIXED", 500, now, now.plusSeconds(3600), 2, null);
        assertFalse(p.startedAt(now.minusSeconds(1)));
        assertTrue(p.startedAt(now));
        assertFalse(p.endedAt(now.plusSeconds(3600)));
        assertTrue(p.endedAt(now.plusSeconds(3601)));
        assertFalse(p.usedUp());
        p.recordUse();
        p.recordUse();
        assertTrue(p.usedUp());
        assertEquals(2, p.usedCount());
    }

    @Test void zeroMaxUsesMeansUnlimited() {
        PromoCode p = new PromoCode("FREE", "FIXED", 1, null, null, 0, null);
        for (int i = 0; i < 100; i++) p.recordUse();
        assertFalse(p.usedUp());
    }
}
