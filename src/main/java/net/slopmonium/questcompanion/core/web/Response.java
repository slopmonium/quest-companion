package net.slopmonium.questcompanion.core.web;

import net.slopmonium.questcompanion.core.json.JsonWriter;

import java.nio.charset.StandardCharsets;

/** What an {@link Endpoint} answers; turned into bytes on the wire by {@link EndpointHandler}. */
public record Response(int status, String contentType, byte[] body, String cacheControl) {

    private static final String JSON = "application/json; charset=utf-8";
    private static final String NO_STORE = "no-store";

    public static Response json(Object body) {
        return new Response(200, JSON, JsonWriter.write(body).getBytes(StandardCharsets.UTF_8), NO_STORE);
    }

    public static Response png(byte[] data) {
        // Handles are only stable within one game session, so allow short caching only.
        return new Response(200, "image/png", data, "private, max-age=300");
    }

    public static Response asset(byte[] data, String contentType) {
        return new Response(200, contentType, data, "no-cache");
    }

    public static Response notFound() {
        return error(404, "not-found");
    }

    public static Response badRequest(String reason) {
        return error(400, reason);
    }

    public static Response unavailable() {
        return error(503, "not-in-world");
    }

    public static Response error(int status, String code) {
        String body = JsonWriter.write(java.util.Map.of("error", code));
        return new Response(status, JSON, body.getBytes(StandardCharsets.UTF_8), NO_STORE);
    }
}
