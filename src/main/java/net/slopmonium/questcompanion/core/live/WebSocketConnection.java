package net.slopmonium.questcompanion.core.live;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;

/**
 * One upgraded websocket. Writes happen on the connection's own writer thread from a {@link CoalescingOutbox},
 * so publishing never blocks and a stalled browser can only hold up itself, with bounded memory.
 * The reader answers pings and close; its idle timeout ends connections whose browser stopped responding.
 */
final class WebSocketConnection {

    private final Socket socket;
    private final OutputStream out;
    private final CoalescingOutbox outbox = new CoalescingOutbox();
    private volatile boolean open = true;

    WebSocketConnection(Socket socket, String name) throws IOException {
        this.socket = socket;
        this.out = socket.getOutputStream();
        Thread writer = new Thread(this::writeLoop, name + "-Writer");
        writer.setDaemon(true);
        writer.start();
    }

    boolean isOpen() {
        return open;
    }

    /** Never blocks. A newer frame with the same key replaces one not yet written. */
    void send(String key, byte[] frame) {
        if (open) outbox.offer(key, frame);
    }

    int pendingFrames() {
        return outbox.size();
    }

    /** Blocks reading client frames until the connection ends. */
    void readUntilClosed() {
        try (InputStream in = socket.getInputStream()) {
            while (open) {
                WebSocketFrames.Frame frame = WebSocketFrames.read(in);
                switch (frame.opcode()) {
                    case WebSocketFrames.OP_PING -> send("pong", WebSocketFrames.encode(WebSocketFrames.OP_PONG, frame.payload()));
                    case WebSocketFrames.OP_CLOSE -> {
                        // We close the socket outright rather than waiting to echo the close frame: a peer
                        // that stopped reading could otherwise pin the writer thread and socket forever.
                        return;
                    }
                    default -> {
                        // Pongs keep the connection alive; the page sends nothing else we act on.
                    }
                }
            }
        } catch (IOException e) {
            // protocol errors, the peer going away, and the idle timeout (no pong to our pings for too long)
        } finally {
            close();
        }
    }

    private void writeLoop() {
        try {
            CoalescingOutbox.Item item;
            while ((item = outbox.take()) != null) {
                out.write(item.frame());
                out.flush();
            }
        } catch (IOException | InterruptedException e) {
            // socket gone; fall through to close
        } finally {
            close();
        }
    }

    void close() {
        open = false;
        outbox.close();
        try {
            socket.close();
        } catch (IOException ignored) {
            // already gone
        }
    }
}
