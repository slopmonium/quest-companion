package net.slopmonium.questcompanion.core.live;

import net.slopmonium.questcompanion.core.json.JsonWriter;
import net.slopmonium.questcompanion.core.web.AccessPolicy;
import net.slopmonium.questcompanion.core.web.ErrorReporter;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Pushes {@link LiveEvent}s to companion pages over websockets ({@code ws://127.0.0.1:<port>/live}).
 * Listens on loopback only and accepts only handshakes whose Origin is the companion page.
 */
public final class LiveUpdateServer implements LiveEventSink {

    static final int MAX_CONNECTIONS = 16;
    /** Sockets being served at once, including ones still handshaking; extra ones are closed immediately. */
    static final int MAX_SOCKETS = MAX_CONNECTIONS + 8;
    private static final int HANDSHAKE_TIMEOUT_MS = 5_000;
    private static final int PING_INTERVAL_SECONDS = 20;
    private static final int IDLE_TIMEOUT_MS = 65_000;

    private final ErrorReporter errors;
    private volatile int pagePort = -1;
    private final Set<WebSocketConnection> connections = ConcurrentHashMap.newKeySet();
    private ServerSocket serverSocket;
    private ScheduledExecutorService scheduler;
    private final AtomicInteger threadIds = new AtomicInteger();
    private final Semaphore sockets = new Semaphore(MAX_SOCKETS);

    public LiveUpdateServer(ErrorReporter errors) {
        this.errors = errors;
    }

    /**
     * @param port     port to listen on (0 = any free port)
     * @param pagePort port of the HTTP server serving the page; handshakes must come from that origin
     */
    public synchronized void start(int port, int pagePort) throws IOException {
        if (serverSocket != null) return;
        this.pagePort = pagePort;
        ServerSocket socket = new ServerSocket();
        socket.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 16);
        serverSocket = socket;
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> daemon(r, "QuestCompanion-Live-Ping"));
        scheduler.scheduleAtFixedRate(this::pingAll, PING_INTERVAL_SECONDS, PING_INTERVAL_SECONDS, TimeUnit.SECONDS);
        daemon(() -> acceptLoop(socket), "QuestCompanion-Live-Accept").start();
    }

    public synchronized void stop() {
        if (serverSocket == null) return;
        try {
            serverSocket.close();
        } catch (IOException ignored) {
            // closing anyway
        }
        connections.forEach(WebSocketConnection::close);
        connections.clear();
        scheduler.shutdownNow();
        serverSocket = null;
        scheduler = null;
    }

    public synchronized int port() {
        return serverSocket == null ? -1 : serverSocket.getLocalPort();
    }

    @Override
    public boolean hasListeners() {
        return !connections.isEmpty();
    }

    /**
     * Never blocks the caller (the game thread). Each connection keeps only the newest event of each type,
     * so bursts and stalled browsers cannot build up a backlog.
     */
    @Override
    public void publish(LiveEvent event) {
        if (connections.isEmpty()) return;
        byte[] frame = WebSocketFrames.text(JsonWriter.write(event));
        connections.forEach(c -> c.send("event:" + event.type(), frame));
    }

    /** Frames waiting across all connections; bounded by connections x event types. For tests and diagnostics. */
    int pendingFrames() {
        return connections.stream().mapToInt(WebSocketConnection::pendingFrames).sum();
    }

    int connectionCount() {
        return connections.size();
    }

    private void pingAll() {
        byte[] ping = WebSocketFrames.encode(WebSocketFrames.OP_PING, new byte[0]);
        connections.forEach(c -> c.send("ping", ping));
        connections.removeIf(c -> !c.isOpen());
    }

    private void acceptLoop(ServerSocket socket) {
        while (!socket.isClosed()) {
            try {
                Socket client = socket.accept();
                if (!sockets.tryAcquire()) {
                    client.close(); // too many at once; a real page retries with backoff
                    continue;
                }
                String name = "QuestCompanion-Live-" + threadIds.incrementAndGet();
                daemon(() -> {
                    try {
                        serve(client, name);
                    } finally {
                        sockets.release();
                    }
                }, name).start();
            } catch (IOException e) {
                if (socket.isClosed()) return;
                errors.report("Live update server accept failed", e);
                try {
                    Thread.sleep(250); // e.g. out of file handles: don't spin
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    private void serve(Socket client, String name) {
        WebSocketConnection connection = null;
        try {
            client.setSoTimeout(HANDSHAKE_TIMEOUT_MS);
            client.setTcpNoDelay(true);
            WebSocketHandshake.UpgradeRequest request = WebSocketHandshake.read(client.getInputStream());
            Optional<String> refusal = WebSocketHandshake.checkProtocol(request)
                    .or(() -> AccessPolicy.checkLiveSocket(client.getInetAddress().isLoopbackAddress(),
                            request.header("Host"), request.header("Origin"), pagePort));
            OutputStream out = client.getOutputStream();
            if (refusal.isPresent()) {
                out.write(WebSocketHandshake.refusal(statusFor(refusal.get()), refusal.get()));
                out.flush();
                return;
            }
            if (connections.size() >= MAX_CONNECTIONS) {
                out.write(WebSocketHandshake.refusal(503, "too-many-connections"));
                out.flush();
                return;
            }
            out.write(WebSocketHandshake.acceptResponse(request.header("Sec-WebSocket-Key")));
            out.flush();
            client.setSoTimeout(IDLE_TIMEOUT_MS);
            connection = new WebSocketConnection(client, name);
            connections.add(connection);
            connection.send("event:hello", WebSocketFrames.text(JsonWriter.write(new LiveEvent("hello", null))));
            connection.readUntilClosed();
        } catch (IOException e) {
            // client went away or sent garbage; nothing to report
        } finally {
            if (connection != null) {
                connections.remove(connection);
                connection.close();
            } else {
                try {
                    client.close();
                } catch (IOException ignored) {
                    // already gone
                }
            }
        }
    }

    private static int statusFor(String refusal) {
        return switch (refusal) {
            case "not-found" -> 404;
            case "not-local", "forbidden-host", "missing-origin", "forbidden-origin" -> 403;
            default -> 400;
        };
    }

    private static Thread daemon(Runnable r, String name) {
        Thread t = new Thread(r, name);
        t.setDaemon(true);
        return t;
    }
}
