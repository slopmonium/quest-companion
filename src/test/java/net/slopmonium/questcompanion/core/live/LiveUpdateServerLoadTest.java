package net.slopmonium.questcompanion.core.live;

import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Long-session failure modes: stalled browsers, connection churn, and sockets that never handshake. */
class LiveUpdateServerLoadTest {

    private static final int PAGE_PORT = 8765;

    /** Completes a websocket handshake on a raw socket, then (by not reading) behaves like a frozen tab. */
    private static Socket stalledClient(int port) throws Exception {
        Socket s = new Socket("127.0.0.1", port);
        s.setReceiveBufferSize(1024);
        OutputStream out = s.getOutputStream();
        out.write(("GET /live HTTP/1.1\r\nHost: 127.0.0.1:" + port + "\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                + "Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==\r\nSec-WebSocket-Version: 13\r\nOrigin: http://127.0.0.1:" + PAGE_PORT
                + "\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1));
        out.flush();
        InputStream in = s.getInputStream();
        StringBuilder head = new StringBuilder();
        while (!head.toString().endsWith("\r\n\r\n")) head.append((char) in.read());
        assertTrue(head.toString().startsWith("HTTP/1.1 101"));
        return s;
    }

    private static int liveThreads() {
        return (int) Thread.getAllStackTraces().keySet().stream().filter(t -> t.getName().startsWith("QuestCompanion-Live-") && t.isAlive()).count();
    }

    @Test
    void stalledBrowserCannotBuildUpABacklog() throws Exception {
        LiveUpdateServer server = new LiveUpdateServer((m, e) -> { });
        server.start(0, PAGE_PORT);
        try (Socket stalled = stalledClient(server.port())) {
            for (int i = 0; i < 50 && server.connectionCount() == 0; i++) Thread.sleep(20);
            long start = System.nanoTime();
            for (int i = 0; i < 200_000; i++) {
                server.publish(LiveEvent.crafting("Terminal " + i)); // ~5/s in game; this is ~11 hours' worth
            }
            long millis = (System.nanoTime() - start) / 1_000_000;
            assertTrue(millis < 5_000, "publishing must not block on a stalled client, took " + millis + " ms");
            assertTrue(server.pendingFrames() <= 3, "backlog must stay bounded, was " + server.pendingFrames());
        } finally {
            server.stop();
        }
    }

    @Test
    void connectionChurnReleasesConnectionsAndThreads() throws Exception {
        LiveUpdateServer server = new LiveUpdateServer((m, e) -> { });
        server.start(0, PAGE_PORT);
        try {
            int baseline = liveThreads();
            for (int i = 0; i < 300; i++) {
                try (Socket s = stalledClient(server.port())) {
                    server.publish(LiveEvent.crafting(null));
                }
            }
            for (int i = 0; i < 100 && (server.connectionCount() > 0 || liveThreads() > baseline); i++) Thread.sleep(50);
            assertEquals(0, server.connectionCount());
            assertTrue(liveThreads() <= baseline, "threads leaked: " + liveThreads() + " > " + baseline);
        } finally {
            server.stop();
        }
    }

    @Test
    void socketsThatNeverHandshakeAreCappedAndReleased() throws Exception {
        LiveUpdateServer server = new LiveUpdateServer((m, e) -> { });
        server.start(0, PAGE_PORT);
        List<Socket> idle = new ArrayList<>();
        try {
            int baseline = liveThreads();
            for (int i = 0; i < 60; i++) idle.add(new Socket("127.0.0.1", server.port()));
            Thread.sleep(500);
            assertTrue(liveThreads() - baseline <= LiveUpdateServer.MAX_SOCKETS, "serving threads must be capped");
            Thread.sleep(6_000); // handshake timeout
            assertTrue(liveThreads() <= baseline, "handshake threads must end");
            // And a real page can still connect afterwards.
            try (Socket ok = stalledClient(server.port())) {
                assertTrue(ok.isConnected());
            }
        } finally {
            for (Socket s : idle) s.close();
            server.stop();
        }
    }
}
