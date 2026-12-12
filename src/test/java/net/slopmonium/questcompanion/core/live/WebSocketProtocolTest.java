package net.slopmonium.questcompanion.core.live;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebSocketProtocolTest {

    @Test
    void acceptKeyMatchesRfc6455Example() {
        // RFC 6455 section 1.3
        assertEquals("s3pPLMBiTxaQ9kYGzzhZRbK+xOo=", WebSocketHandshake.acceptKey("dGhlIHNhbXBsZSBub25jZQ=="));
    }

    @Test
    void parsesAndValidatesTheUpgradeRequest() throws Exception {
        String raw = "GET /live HTTP/1.1\r\nHost: 127.0.0.1:8766\r\nUpgrade: websocket\r\nConnection: keep-alive, Upgrade\r\n"
                + "Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==\r\nSec-WebSocket-Version: 13\r\nOrigin: http://127.0.0.1:8765\r\n\r\n";
        var request = WebSocketHandshake.read(new ByteArrayInputStream(raw.getBytes(StandardCharsets.ISO_8859_1)));
        assertEquals("http://127.0.0.1:8765", request.header("origin"));
        assertTrue(WebSocketHandshake.checkProtocol(request).isEmpty());

        String wrongPath = raw.replace("GET /live", "GET /other");
        assertEquals("not-found", WebSocketHandshake.checkProtocol(
                WebSocketHandshake.read(new ByteArrayInputStream(wrongPath.getBytes(StandardCharsets.ISO_8859_1)))).orElse(""));
        String noUpgrade = raw.replace("Upgrade: websocket\r\n", "");
        assertEquals("not-websocket", WebSocketHandshake.checkProtocol(
                WebSocketHandshake.read(new ByteArrayInputStream(noUpgrade.getBytes(StandardCharsets.ISO_8859_1)))).orElse(""));
    }

    @Test
    void encodesLengthsAndDecodesMaskedClientFrames() throws Exception {
        assertEquals(2 + 5, WebSocketFrames.text("hello").length);
        assertEquals(4 + 300, WebSocketFrames.encode(WebSocketFrames.OP_TEXT, new byte[300]).length);
        assertEquals(10 + 70_000, WebSocketFrames.encode(WebSocketFrames.OP_TEXT, new byte[70_000]).length);

        byte[] mask = {1, 2, 3, 4};
        byte[] payload = "ping".getBytes(StandardCharsets.UTF_8);
        byte[] frame = new byte[2 + 4 + payload.length];
        frame[0] = (byte) 0x89; // FIN + ping
        frame[1] = (byte) (0x80 | payload.length);
        System.arraycopy(mask, 0, frame, 2, 4);
        for (int i = 0; i < payload.length; i++) frame[6 + i] = (byte) (payload[i] ^ mask[i & 3]);
        var decoded = WebSocketFrames.read(new ByteArrayInputStream(frame));
        assertEquals(WebSocketFrames.OP_PING, decoded.opcode());
        assertEquals("ping", new String(decoded.payload(), StandardCharsets.UTF_8));

        byte[] unmasked = {(byte) 0x81, 0x01, 'x'};
        assertThrows(WebSocketFrames.ProtocolException.class, () -> WebSocketFrames.read(new ByteArrayInputStream(unmasked)));
    }
}
