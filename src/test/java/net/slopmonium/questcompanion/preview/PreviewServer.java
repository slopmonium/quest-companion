package net.slopmonium.questcompanion.preview;

import net.slopmonium.questcompanion.core.web.CompanionRoutes;
import net.slopmonium.questcompanion.core.web.CompanionWebServer;

/**
 * Runs the real web layer against sample data, without Minecraft. For UI work and README screenshots:
 * {@code ./gradlew previewServer}, then open http://127.0.0.1:8765/
 */
public final class PreviewServer {

    private PreviewServer() {
    }

    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8765;
        CompanionWebServer server = CompanionRoutes.install(
                new CompanionWebServer((message, error) -> error.printStackTrace()),
                new SampleQuestBook(), new SampleRecipes(), new SampleFiller(), new ResourceImages());
        server.start(port);
        System.out.println("Preview running at http://127.0.0.1:" + server.port() + "/  (Ctrl+C to stop)");
        Thread.currentThread().join();
    }
}
