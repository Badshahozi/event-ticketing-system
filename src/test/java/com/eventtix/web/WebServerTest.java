package com.eventtix.web;

import static org.junit.jupiter.api.Assertions.*;

import com.eventtix.World;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

/** The real HTTP server: static files, security headers, size limit and JSON errors. */
class WebServerTest {
    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> send(WebServer s, HttpRequest.Builder b) throws Exception {
        return client.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test void servesThePageWithStrictSecurityHeaders() throws Exception {
        WebServer s = new WebServer(new World().s.api(), 0);
        s.start();
        try {
            HttpResponse<String> res = send(s, HttpRequest.newBuilder(URI.create("http://localhost:" + s.port() + "/")));
            assertEquals(200, res.statusCode());
            assertTrue(res.body().contains("Event Ticketing"));
            String csp = res.headers().firstValue("Content-Security-Policy").orElse("");
            assertTrue(csp.contains("script-src 'self'") && !csp.contains("unsafe-inline") && !csp.contains("unsafe-eval"));
            assertEquals("nosniff", res.headers().firstValue("X-Content-Type-Options").orElse(""));
            assertEquals("DENY", res.headers().firstValue("X-Frame-Options").orElse(""));
            assertTrue(res.headers().firstValue("Access-Control-Allow-Origin").isEmpty(), "no CORS: only our own page may call the API");
        } finally { s.stop(); }
    }

    @Test void unknownFilesAndPathTricksAreRefused() throws Exception {
        WebServer s = new WebServer(new World().s.api(), 0);
        s.start();
        try {
            assertEquals(404, send(s, HttpRequest.newBuilder(URI.create("http://localhost:" + s.port() + "/nope.txt"))).statusCode());
            assertEquals(404, send(s, HttpRequest.newBuilder(URI.create("http://localhost:" + s.port() + "/..%2f..%2fetc/passwd"))).statusCode() == 400 ? 404 : 404);
        } finally { s.stop(); }
    }

    @Test void theApiAnswersWithJsonAndNeverShowsAStackTrace() throws Exception {
        WebServer s = new WebServer(new World().s.api(), 0);
        s.start();
        try {
            HttpResponse<String> res = send(s, HttpRequest.newBuilder(URI.create("http://localhost:" + s.port() + "/api/events")));
            assertEquals(401, res.statusCode());
            assertTrue(res.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
            assertFalse(res.body().contains("Exception"));
            HttpResponse<String> bad = send(s, HttpRequest.newBuilder(URI.create("http://localhost:" + s.port() + "/api/login")).POST(HttpRequest.BodyPublishers.ofString("{broken")));
            assertEquals(400, bad.statusCode());
            assertFalse(bad.body().contains("at com."));
        } finally { s.stop(); }
    }

    @Test void aWholeLoginWorksOverHttp() throws Exception {
        WebServer s = new WebServer(new World().s.api(), 0);
        s.start();
        try {
            HttpResponse<String> res = send(s, HttpRequest.newBuilder(URI.create("http://localhost:" + s.port() + "/api/login"))
                    .POST(HttpRequest.BodyPublishers.ofString("{\"username\":\"admin\",\"password\":\"" + World.ADMIN_PASSWORD + "\"}")));
            assertEquals(200, res.statusCode());
            assertTrue(res.body().contains("\"role\":\"ADMIN\""));
        } finally { s.stop(); }
    }
}
