package net.slopmonium.questcompanion.core.live;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Reads and checks the HTTP upgrade request of an RFC 6455 websocket handshake. */
final class WebSocketHandshake {

    static final String PATH = "/live";
    private static final String GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    private static final int MAX_HEADER_BYTES = 8192;

    /** A parsed request: request line parts plus lower-cased header names. */
    record UpgradeRequest(String method, String path, Map<String, String> headers) {
        String header(String name) {
            return headers.get(name.toLowerCase(Locale.ROOT));
        }
    }

    private WebSocketHandshake() {
    }

    static UpgradeRequest read(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        int matched = 0;
        while (matched < 4) {
            int b = in.read();
            if (b < 0) throw new IOException("Connection closed during handshake");
            buf.write(b);
            if (buf.size() > MAX_HEADER_BYTES) throw new IOException("Handshake too large");
            matched = (b == (matched % 2 == 0 ? '\r' : '\n')) ? matched + 1 : (b == '\r' ? 1 : 0);
        }
        String[] lines = buf.toString(StandardCharsets.ISO_8859_1).split("\r\n");
        String[] requestLine = lines[0].split(" ");
        if (requestLine.length != 3) throw new IOException("Bad request line");
        Map<String, String> headers = new HashMap<>();
        for (int i = 1; i < lines.length; i++) {
            int colon = lines[i].indexOf(':');
            if (colon > 0) {
                headers.put(lines[i].substring(0, colon).trim().toLowerCase(Locale.ROOT), lines[i].substring(colon + 1).trim());
            }
        }
        return new UpgradeRequest(requestLine[0], requestLine[1], headers);
    }

    /** @return a refusal code if this is not a well-formed websocket upgrade for our path */
    static Optional<String> checkProtocol(UpgradeRequest request) {
        if (!"GET".equals(request.method())) return Optional.of("get-only");
        if (!PATH.equals(request.path())) return Optional.of("not-found");
        String upgrade = request.header("Upgrade");
        String connection = request.header("Connection");
        if (upgrade == null || !upgrade.equalsIgnoreCase("websocket")) return Optional.of("not-websocket");
        if (connection == null || !connection.toLowerCase(Locale.ROOT).contains("upgrade")) return Optional.of("not-websocket");
        if (!"13".equals(request.header("Sec-WebSocket-Version"))) return Optional.of("bad-version");
        String key = request.header("Sec-WebSocket-Key");
        try {
            if (key == null || Base64.getDecoder().decode(key).length != 16) return Optional.of("bad-key");
        } catch (IllegalArgumentException e) {
            return Optional.of("bad-key");
        }
        return Optional.empty();
    }

    static String acceptKey(String clientKey) {
        try {
            byte[] sha1 = MessageDigest.getInstance("SHA-1").digest((clientKey + GUID).getBytes(StandardCharsets.ISO_8859_1));
            return Base64.getEncoder().encodeToString(sha1);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static byte[] acceptResponse(String clientKey) {
        return ("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                + "Sec-WebSocket-Accept: " + acceptKey(clientKey) + "\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1);
    }

    static byte[] refusal(int status, String reason) {
        String text = status == 403 ? "Forbidden" : status == 404 ? "Not Found" : status == 503 ? "Service Unavailable" : "Bad Request";
        return ("HTTP/1.1 " + status + " " + text + "\r\nContent-Type: text/plain\r\nContent-Length: " + reason.length()
                + "\r\nConnection: close\r\n\r\n" + reason).getBytes(StandardCharsets.ISO_8859_1);
    }
}
