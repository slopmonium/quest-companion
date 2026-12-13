package net.slopmonium.questcompanion.core.web;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Owns the HTTP server's lifecycle. Knows nothing about what the routes do. */
public final class CompanionWebServer {

    private record Route(Endpoint endpoint, boolean action) {
    }

    static final int WORKERS = 4;
    static final int QUEUE_CAPACITY = 64;

    private final Map<String, Route> routes = new LinkedHashMap<>();
    private final ErrorReporter errors;
    private HttpServer server;
    private ExecutorService executor;

    public CompanionWebServer(ErrorReporter errors) {
        this.errors = errors;
    }

    /** Registers an endpoint for every path starting with {@code prefix}. Longest prefix wins. */
    public CompanionWebServer route(String prefix, Endpoint endpoint) {
        return add(prefix, new Route(endpoint, false));
    }

    /** Registers a state-changing POST route, guarded against cross-site requests. */
    public CompanionWebServer action(String prefix, Endpoint endpoint) {
        return add(prefix, new Route(endpoint, true));
    }

    private CompanionWebServer add(String prefix, Route route) {
        if (server != null) {
            throw new IllegalStateException("Routes must be added before start()");
        }
        routes.put(prefix, route);
        return this;
    }

    public synchronized void start(int port) throws IOException {
        if (server != null) {
            return;
        }
        HttpServer http = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 16);
        routes.forEach((prefix, route) -> http.createContext(prefix, new EndpointHandler(prefix, route.endpoint(), route.action(), errors)));
        AtomicInteger n = new AtomicInteger();
        // Bounded queue: if the game stalls (world load, long GC) requests cannot pile up without limit.
        // When full, the accepting thread runs the request itself, which naturally slows new connections.
        executor = new ThreadPoolExecutor(WORKERS, WORKERS, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(QUEUE_CAPACITY), r -> {
            Thread t = new Thread(r, "QuestCompanion-HTTP-" + n.incrementAndGet());
            t.setDaemon(true);
            return t;
        }, new ThreadPoolExecutor.CallerRunsPolicy());
        http.setExecutor(executor);
        http.start();
        server = http;
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(0);
            executor.shutdownNow();
            server = null;
            executor = null;
        }
    }

    public synchronized int port() {
        return server == null ? -1 : server.getAddress().getPort();
    }
}
