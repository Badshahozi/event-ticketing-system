package com.eventtix.service;

import com.eventtix.domain.PromoCode;

import java.time.Instant;
import java.util.List;

/** What a user interface may do with promo codes. The real service and its protection proxy both implement it. */
public interface PromoOperations {
    PromoCode create(String code, String kind, long value, Instant validFrom, Instant validUntil, int maxUses, String eventId);
    List<PromoCode> list();
    List<String> kinds();
}
