package net.slopmonium.questcompanion.core;

import net.slopmonium.questcompanion.core.web.CompanionWebServer;
import net.slopmonium.questcompanion.core.web.Response;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WebServerTest {

    private static HttpResponse<Void> send(int port, String method, String path, Map<String, String> headers) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .method(method, HttpRequest.BodyPublishers.noBody());
        headers.forEach(request::header);
        return HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY).build()
                .send(request.build(), HttpResponse.BodyHandlers.discarding());
    }

    private static int status(int port, String method, String path, Map<String, String> headers) throws Exception {
        return send(port, method, path, headers).statusCode();
    }

    @Test
    void readRoutesAreGetOnlyAndActionsRequireSameOriginAndHeader() throws Exception {
        CompanionWebServer server = new CompanionWebServer((m, e) -> { })
                .route("/api/read", r -> Response.json(Map.of("tail", r.tail())))
                .action("/api/act/", r -> Response.json(Map.of("ok", true)));
        server.start(0);
        int port = server.port();
        String self = "http://127.0.0.1:" + port;
        try {
            assertEquals(200, status(port, "GET", "/api/read", Map.of()));
            assertEquals(405, status(port, "POST", "/api/read", Map.of()));
            assertEquals(405, status(port, "GET", "/api/act/x", Map.of()));
            // Missing custom header, foreign origin, missing origin: all refused.
            assertEquals(403, status(port, "POST", "/api/act/x", Map.of("Origin", self)));
            assertEquals(403, status(port, "POST", "/api/act/x", Map.of("Origin", "http://evil.example", "X-Quest-Companion", "1")));
            assertEquals(403, status(port, "POST", "/api/act/x", Map.of("X-Quest-Companion", "1")));
            assertEquals(200, status(port, "POST", "/api/act/x", Map.of("Origin", self, "X-Quest-Companion", "1")));
            assertEquals(404, status(port, "GET", "/nope", Map.of()));
            // Another website in the browser trying to load our data or images.
            assertEquals(403, status(port, "GET", "/api/read", Map.of("Sec-Fetch-Site", "cross-site")));
            assertEquals(200, status(port, "GET", "/api/read", Map.of("Sec-Fetch-Site", "same-origin")));
            HttpResponse<Void> ok = send(port, "GET", "/api/read", new HashMap<>());
            assertEquals("same-origin", ok.headers().firstValue("Cross-Origin-Resource-Policy").orElse(""));
            assertEquals("DENY", ok.headers().firstValue("X-Frame-Options").orElse(""));
            assertEquals(false, ok.headers().firstValue("Access-Control-Allow-Origin").isPresent());
        } finally {
            server.stop();
        }
    }
}
