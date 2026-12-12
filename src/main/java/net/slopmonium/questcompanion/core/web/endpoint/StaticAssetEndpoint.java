package net.slopmonium.questcompanion.core.web.endpoint;

import net.slopmonium.questcompanion.core.web.Endpoint;
import net.slopmonium.questcompanion.core.web.Request;
import net.slopmonium.questcompanion.core.web.Response;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;

/** Serves the bundled web UI from the classpath. Only a fixed allow-list of files is reachable. */
public final class StaticAssetEndpoint implements Endpoint {

    private static final Map<String, String> FILES = Map.of(
            "", "text/html; charset=utf-8",
            "index.html", "text/html; charset=utf-8",
            "app.css", "text/css; charset=utf-8",
            "app.js", "text/javascript; charset=utf-8",
            "favicon.svg", "image/svg+xml");

    private final String root;

    /** @param root classpath folder holding the assets, e.g. {@code "/questcompanion-web/"} */
    public StaticAssetEndpoint(String root) {
        this.root = root.endsWith("/") ? root : root + "/";
    }

    @Override
    public Response handle(Request request) {
        String name = request.tail();
        String type = FILES.get(name);
        if (type == null) {
            return Response.notFound();
        }
        String file = name.isEmpty() ? "index.html" : name;
        try (InputStream in = StaticAssetEndpoint.class.getResourceAsStream(root + file)) {
            return in == null ? Response.notFound() : Response.asset(in.readAllBytes(), type);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
