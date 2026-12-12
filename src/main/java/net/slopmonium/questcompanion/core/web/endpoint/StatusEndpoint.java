package net.slopmonium.questcompanion.core.web.endpoint;

import net.slopmonium.questcompanion.core.port.QuestBookSource;
import net.slopmonium.questcompanion.core.web.Endpoint;
import net.slopmonium.questcompanion.core.web.Request;
import net.slopmonium.questcompanion.core.web.Response;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntSupplier;

/** {@code /api/status}: whether you are in a world, and where the live-updates websocket listens (-1 if off). */
public final class StatusEndpoint implements Endpoint {

    private final QuestBookSource quests;
    private final IntSupplier livePort;

    public StatusEndpoint(QuestBookSource quests, IntSupplier livePort) {
        this.quests = quests;
        this.livePort = livePort;
    }

    @Override
    public Response handle(Request request) {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("inWorld", quests.isAvailable());
        status.put("livePort", livePort.getAsInt());
        return Response.json(status);
    }
}
