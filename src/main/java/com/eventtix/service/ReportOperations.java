package com.eventtix.service;

import java.util.List;

public interface ReportOperations {
    IssuedReport salesReport(String eventId, String format);
    List<String> formats();
}
