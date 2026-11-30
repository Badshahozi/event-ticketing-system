package com.eventtix.service;

import com.eventtix.domain.PromoCode;
import com.eventtix.domain.Role;

import java.time.Instant;
import java.util.List;

/** Protection Proxy (L11): only the organiser manages promo codes. The real service has no role checks. */
public class SecuredPromoService implements PromoOperations {
    private final PromoOperations real;
    private final SessionContext session;

    public SecuredPromoService(PromoOperations real, SessionContext session) {
        this.real = real;
        this.session = session;
    }

    private void admin() {
        if (session.role() != Role.ADMIN) throw new AccessDeniedException("Only an administrator can manage promo codes");
    }

    @Override public PromoCode create(String code, String kind, long value, Instant validFrom, Instant validUntil, int maxUses, String eventId) {
        admin();
        return real.create(code, kind, value, validFrom, validUntil, maxUses, eventId);
    }

    @Override public List<PromoCode> list() { admin(); return real.list(); }

    @Override public List<String> kinds() { admin(); return real.kinds(); }
}
