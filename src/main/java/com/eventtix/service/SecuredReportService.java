package com.eventtix.service;

import com.eventtix.domain.Role;

import java.util.List;

/** Protection Proxy (L11): revenue figures are for the organiser only. */
public class SecuredReportService implements ReportOperations {
    private final ReportOperations real;
    private final SessionContext session;

    public SecuredReportService(ReportOperations real, SessionContext session) {
        this.real = real;
        this.session = session;
    }

    @Override public IssuedReport salesReport(String eventId, String format) {
        if (session.role() != Role.ADMIN) throw new AccessDeniedException("Only an administrator can see sales reports");
        return real.salesReport(eventId, format);
    }

    @Override public List<String> formats() { return real.formats(); }
}
