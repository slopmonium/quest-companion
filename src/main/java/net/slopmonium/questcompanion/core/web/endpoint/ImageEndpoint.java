package net.slopmonium.questcompanion.core.web.endpoint;

import net.slopmonium.questcompanion.core.port.ImageSource;
import net.slopmonium.questcompanion.core.web.Endpoint;
import net.slopmonium.questcompanion.core.web.Request;
import net.slopmonium.questcompanion.core.web.Response;

/** {@code /img/<handle>.png?scale=N}: icons and recipe pictures. */
public final class ImageEndpoint implements Endpoint {

    static final int DEFAULT_SCALE = 2;
    static final int MAX_SCALE = 8;

    private final ImageSource images;

    public ImageEndpoint(ImageSource images) {
        this.images = images;
    }

    @Override
    public Response handle(Request request) {
        String handle = request.tail().endsWith(".png") ? request.tail().substring(0, request.tail().length() - 4) : request.tail();
        if (handle.isEmpty()) {
            return Response.badRequest("missing-handle");
        }
        int scale = Math.max(1, Math.min(MAX_SCALE, request.intParam("scale").orElse(DEFAULT_SCALE)));
        return images.png(handle, scale).map(Response::png).orElseGet(Response::notFound);
    }
}
