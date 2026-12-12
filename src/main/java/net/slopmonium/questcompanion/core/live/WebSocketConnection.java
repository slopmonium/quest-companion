package net.slopmonium.questcompanion.core.live;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;

/** One upgraded websocket: sends frames, and answers the client's pings and close. */
final class WebSocketConnection {

    private final Socket socket;
    private final OutputStream out;
    private volatile boolean open = true;

    WebSocketConnection(Socket socket) throws IOException {
        this.socket = socket;
        this.out = socket.getOutputStream();
    }

    boolean isOpen() {
        return open;
    }

    void send(byte[] frame) {
        if (!open) return;
        try {
            synchronized (out) {
                out.write(frame);
                out.flush();
            }
        } catch (IOException e) {
            close();
        }
    }

    /** Blocks reading client frames until the connection ends. */
    void readUntilClosed() {
        try (InputStream in = socket.getInputStream()) {
            while (open) {
                WebSocketFrames.Frame frame = WebSocketFrames.read(in);
                switch (frame.opcode()) {
                    case WebSocketFrames.OP_PING -> send(WebSocketFrames.encode(WebSocketFrames.OP_PONG, frame.payload()));
                    case WebSocketFrames.OP_CLOSE -> {
                        send(WebSocketFrames.close(1000));
                        close();
                    }
                    default -> {
                        // Pongs keep the connection alive; the page sends nothing else we act on.
                    }
                }
            }
        } catch (WebSocketFrames.ProtocolException e) {
            send(WebSocketFrames.close(e.closeCode));
            close();
        } catch (SocketTimeoutException e) {
            close(); // no pong to our pings for too long
        } catch (IOException e) {
            close();
        }
    }

    void close() {
        open = false;
        try {
            socket.close();
        } catch (IOException ignored) {
            // already gone
        }
    }
}
