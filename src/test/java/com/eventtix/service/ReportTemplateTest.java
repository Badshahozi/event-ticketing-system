package com.eventtix.service;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.World;
import com.eventtix.domain.Booking;
import com.eventtix.domain.Role;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Template Method (L6): the base class fixes the order of the steps, each format fills in how a step looks. */
class ReportTemplateTest {
    private final World w = new World();
    private final String jazz = w.jazz();

    private void sell() {
        w.as(Role.CUSTOMER, "alice");
        Booking b = w.s.bookings().holdBest("alice", jazz, 2);
        w.s.bookings().applyPromo(b.id(), "STUDENT5");
        w.s.bookings().pay(b.id(), "tok_visa");
        w.as(Role.ADMIN, "admin");
    }

    @Test void allThreeFormatsReportTheSameNumbers() {
        sell();
        for (String format : List.of("csv", "text", "html")) {
            String c = w.s.reports().salesReport(jazz, format).content();
            assertTrue(c.contains("alice"), format);
            assertTrue(c.contains("STUDENT5"), format);
            assertTrue(c.contains("115.00"), format + " shows the revenue: 2 x 60.00 - 5.00");
        }
    }

    @Test void eachFormatHasItsOwnFileNameAndType() {
        w.as(Role.ADMIN, "admin");
        IssuedReport csv = w.s.reports().salesReport(jazz, "csv");
        assertTrue(csv.filename().endsWith(".csv"));
        assertEquals("text/csv", csv.contentType());
        assertTrue(w.s.reports().salesReport(jazz, "html").contentType().startsWith("text/html"));
        assertTrue(w.s.reports().salesReport(jazz, "text").filename().endsWith(".txt"));
    }

    @Test void theStepsAlwaysRunInTheSameOrder() {
        StringBuilder log = new StringBuilder();
        SalesReport spy = new SalesReport() {
            @Override public String contentType() { return "x"; }
            @Override public String extension() { return "x"; }
            @Override protected void begin(StringBuilder out, Summary s) { log.append("begin,"); }
            @Override protected void header(StringBuilder out) { log.append("header,"); }
            @Override protected void row(StringBuilder out, Row r) { log.append("row,"); }
            @Override protected void footer(StringBuilder out, Summary s) { log.append("footer,"); }
            @Override protected void end(StringBuilder out) { log.append("end"); }
        };
        SalesReport.Summary s = new SalesReport.Summary("E", "V", 10, 2, 0, 100, 0, 1);
        spy.render(s, List.of(new SalesReport.Row("B1", "a", "A1", null, 100, "PAID"), new SalesReport.Row("B2", "b", "A2", null, 100, "PAID")));
        assertEquals("begin,header,row,row,footer,end", log.toString());
    }

    @Test void htmlReportsEscapeWhatCustomersTyped() {
        SalesReport.Summary s = new SalesReport.Summary("<b>Gala</b>", "A & B", 1, 0, 0, 0, 0, 0);
        String html = new HtmlSalesReport().render(s, List.of(new SalesReport.Row("B1", "<script>alert(1)</script>", "A1", null, 0, "HELD")));
        assertFalse(html.contains("<script>"));
        assertFalse(html.contains("<b>Gala"));
        assertTrue(html.contains("&lt;script&gt;"));
    }

    @Test void csvCellsNeverStartAFormula() {
        assertEquals("'=SUM(A1)", Csv.cell("=SUM(A1)"));
        assertEquals("'+1", Csv.cell("+1"));
        assertEquals("\"a,b\"", Csv.cell("a,b"));
        assertEquals("\"say \"\"hi\"\"\"", Csv.cell("say \"hi\""));
        assertEquals("", Csv.cell(null));
    }

    @Test void anUnknownFormatOrEventIsRefused() {
        w.as(Role.ADMIN, "admin");
        assertThrows(IllegalArgumentException.class, () -> w.s.reports().salesReport(jazz, "pdf"));
        assertThrows(NotFoundException.class, () -> w.s.reports().salesReport("EVT-none", "csv"));
        assertEquals(List.of("csv", "html", "text"), w.s.reports().formats());
    }
}
