package net.slopmonium.questcompanion.core.web.endpoint;

import net.slopmonium.questcompanion.core.port.QuestBookSource;
import net.slopmonium.questcompanion.core.web.Request;
import net.slopmonium.questcompanion.core.web.Response;

import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** Routes backed by the quest book: status, table of contents, chapter map, quest detail. */
public final class QuestEndpoints {

    private final QuestBookSource quests;

    public QuestEndpoints(QuestBookSource quests) {
        this.quests = quests;
    }

    public Response status(Request request) {
        return Response.json(Map.of("inWorld", quests.isAvailable()));
    }

    public Response book(Request request) {
        return whenAvailable(quests::book);
    }

    public Response chapter(Request request) {
        return request.tail().isEmpty() ? Response.badRequest("missing-id") : whenAvailable(() -> quests.chapter(request.tail()));
    }

    public Response quest(Request request) {
        return request.tail().isEmpty() ? Response.badRequest("missing-id") : whenAvailable(() -> quests.quest(request.tail()));
    }

    private Response whenAvailable(Supplier<Optional<?>> lookup) {
        if (!quests.isAvailable()) {
            return Response.unavailable();
        }
        return lookup.get().<Response>map(Response::json).orElseGet(Response::notFound);
    }
}
