package net.slopmonium.questcompanion.preview;

import net.slopmonium.questcompanion.core.live.LiveEvent;
import net.slopmonium.questcompanion.core.live.LiveUpdateServer;
import net.slopmonium.questcompanion.core.web.CompanionRoutes;
import net.slopmonium.questcompanion.core.web.CompanionWebServer;
import net.slopmonium.questcompanion.core.web.ErrorReporter;

/**
 * Runs the real web layer (and live-updates websocket) against sample data, without Minecraft. For UI work
 * and README screenshots: {@code ./gradlew previewServer}, then open http://127.0.0.1:8765/
 */
public final class PreviewServer {

    private PreviewServer() {
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8765;
        int livePort = args.length > 1 ? Integer.parseInt(args[1]) : port + 1;
        ErrorReporter errors = (message, error) -> error.printStackTrace();
        LiveUpdateServer live = new LiveUpdateServer(errors);
        CompanionWebServer server = CompanionRoutes.install(new CompanionWebServer(errors),
                new SampleQuestBook(), new SampleRecipes(), new SampleFiller(), new ResourceImages(), live::port);
        server.start(port);
        live.start(livePort, server.port());
        System.out.println("Preview running at http://127.0.0.1:" + server.port() + "/  (live updates on " + live.port() + "; Ctrl+C to stop)");
        // Simulate the game noticing inventory changes, so the page's live indicator and re-checks can be seen.
        while (true) {
            Thread.sleep(10_000);
            live.publish(LiveEvent.crafting(SampleFiller.TARGET));
        }
    }
}
