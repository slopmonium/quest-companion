package net.slopmonium.questcompanion.core.web.endpoint;

import net.slopmonium.questcompanion.core.domain.FillCheck;
import net.slopmonium.questcompanion.core.port.RecipeFiller;
import net.slopmonium.questcompanion.core.web.Request;
import net.slopmonium.questcompanion.core.web.Response;

import java.util.ArrayList;
import java.util.List;

/** Routes for pushing recipes into the game: check what can be filled, and fill. */
public final class FillEndpoints {

    static final int MAX_CHECKS = 24;

    private final RecipeFiller filler;

    public FillEndpoints(RecipeFiller filler) {
        this.filler = filler;
    }

    /** GET {@code /api/fill-check?recipes=r1,r2} */
    public Response check(Request request) {
        List<FillCheck> checks = new ArrayList<>();
        for (String handle : request.param("recipes", "").split(",")) {
            if (!handle.isBlank()) checks.add(filler.check(handle.trim()));
            if (checks.size() >= MAX_CHECKS) break;
        }
        return Response.json(checks);
    }

    /** POST {@code /api/fill/<recipe>?max=true} */
    public Response fill(Request request) {
        if (request.tail().isEmpty()) {
            return Response.badRequest("missing-recipe");
        }
        return Response.json(filler.fill(request.tail(), Boolean.parseBoolean(request.param("max", "false"))));
    }
}
