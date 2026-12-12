package net.slopmonium.questcompanion.core.live;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LiveUpdateServerTest {

    private static final int PAGE_PORT = 8765;

    private static CompletableFuture<WebSocket> connect(int port, String origin, LinkedBlockingQueue<String> inbox) {
        WebSocket.Builder builder = HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY).build().newWebSocketBuilder();
        if (origin != null) builder.header("Origin", origin);
        return builder.buildAsync(URI.create("ws://127.0.0.1:" + port + "/live"), new WebSocket.Listener() {
            @Override
            public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                inbox.add(data.toString());
                ws.request(1);
                return null;
            }
        });
    }

    @Test
    void pushesEventsToThePageAndRefusesOtherOrigins() throws Exception {
        LiveUpdateServer server = new LiveUpdateServer((m, e) -> { });
        server.start(0, PAGE_PORT);
        try {
            LinkedBlockingQueue<String> inbox = new LinkedBlockingQueue<>();
            WebSocket ws = connect(server.port(), "http://127.0.0.1:" + PAGE_PORT, inbox).get(5, TimeUnit.SECONDS);
            assertEquals("{\"type\":\"hello\",\"target\":null}", inbox.poll(5, TimeUnit.SECONDS));
            assertTrue(server.hasListeners());

            server.publish(LiveEvent.crafting("ME Crafting Terminal"));
            assertEquals("{\"type\":\"crafting\",\"target\":\"ME Crafting Terminal\"}", inbox.poll(5, TimeUnit.SECONDS));

            ws.sendClose(WebSocket.NORMAL_CLOSURE, "bye").get(5, TimeUnit.SECONDS);
            for (int i = 0; i < 50 && server.hasListeners(); i++) Thread.sleep(50);
            assertTrue(!server.hasListeners());

            // Another website (or no Origin at all) cannot subscribe.
            assertThrows(Exception.class, () -> connect(server.port(), "https://evil.example", new LinkedBlockingQueue<>()).get(5, TimeUnit.SECONDS));
            assertThrows(Exception.class, () -> connect(server.port(), null, new LinkedBlockingQueue<>()).get(5, TimeUnit.SECONDS));
        } finally {
            server.stop();
        }
    }
}
