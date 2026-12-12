package net.slopmonium.questcompanion.core.web;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;

/** Adapts an {@link Endpoint} to the JDK HTTP server: access checks, error handling, writing the response. */
final class EndpointHandler implements HttpHandler {

    private static final String CONTENT_SECURITY_POLICY =
            "default-src 'self'; img-src 'self'; style-src 'self'; script-src 'self'; connect-src 'self' ws://127.0.0.1:* ws://localhost:*; "
                    + "frame-ancestors 'none'; base-uri 'none'; form-action 'none'";

    private final String prefix;
    private final Endpoint endpoint;
    private final boolean action;
    private final ErrorReporter errors;

    /** @param action true for state-changing POST routes, false for read-only GET routes */
    EndpointHandler(String prefix, Endpoint endpoint, boolean action, ErrorReporter errors) {
        this.prefix = prefix;
        this.endpoint = endpoint;
        this.action = action;
        this.errors = errors;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            write(exchange, respond(exchange));
        }
    }

    private Response respond(HttpExchange exchange) {
        var refusal = AccessPolicy.check(facts(exchange), action);
        if (refusal.isPresent()) {
            return refusal.get();
        }
        String path = exchange.getRequestURI().getRawPath();
        String tail = path.length() > prefix.length() ? QueryString.decode(path.substring(prefix.length())) : "";
        Request request = new Request(tail, QueryString.parse(exchange.getRequestURI().getRawQuery()));
        try {
            return endpoint.handle(request);
        } catch (RuntimeException e) {
            errors.report("Request failed: " + path, e);
            return Response.error(500, "internal-error");
        }
    }

    private static RequestFacts facts(HttpExchange exchange) {
        Headers h = exchange.getRequestHeaders();
        InetSocketAddress peer = exchange.getRemoteAddress();
        boolean loopback = peer != null && peer.getAddress() != null && peer.getAddress().isLoopbackAddress();
        return new RequestFacts(loopback, exchange.getRequestMethod(), h.getFirst("Host"), h.getFirst("Origin"),
                h.getFirst("Sec-Fetch-Site"), h.getFirst(AccessPolicy.ACTION_HEADER));
    }

    private static void write(HttpExchange exchange, Response response) throws IOException {
        Headers out = exchange.getResponseHeaders();
        out.set("Content-Type", response.contentType());
        out.set("Cache-Control", response.cacheControl());
        out.set("X-Content-Type-Options", "nosniff");
        // Keep other sites from embedding, framing or reading anything we serve.
        out.set("Cross-Origin-Resource-Policy", "same-origin");
        out.set("X-Frame-Options", "DENY");
        out.set("Referrer-Policy", "no-referrer");
        out.set("Content-Security-Policy", CONTENT_SECURITY_POLICY);
        exchange.sendResponseHeaders(response.status(), response.body().length == 0 ? -1 : response.body().length);
        if (response.body().length > 0) {
            try (OutputStream o = exchange.getResponseBody()) {
                o.write(response.body());
            }
        }
    }
}
