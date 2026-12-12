package net.slopmonium.questcompanion.client;

import net.slopmonium.questcompanion.core.live.LiveUpdateServer;
import net.slopmonium.questcompanion.core.web.CompanionWebServer;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.Optional;

/** Starts/stops the web server and the live-updates websocket, and knows the page URL. */
public final class CompanionService {

    private final CompanionWebServer server;
    private final LiveUpdateServer live;
    private final Logger log;

    public CompanionService(CompanionWebServer server, LiveUpdateServer live, Logger log) {
        this.server = server;
        this.live = live;
        this.log = log;
    }

    public void start(int port, int livePort) {
        try {
            server.start(port);
            log.info("Quest Companion is serving on {}", url().orElse("?"));
        } catch (IOException e) {
            log.error("Quest Companion could not listen on port {} (is it in use? change it in questcompanion-client.toml)", port, e);
            return;
        }
        if (livePort > 0) {
            try {
                live.start(livePort, server.port());
                log.info("Quest Companion live updates on ws://127.0.0.1:{}/live", live.port());
            } catch (IOException e) {
                log.warn("Quest Companion live updates could not listen on port {}; the page will poll instead", livePort, e);
            }
        }
    }

    public void stop() {
        live.stop();
        server.stop();
    }

    public Optional<String> url() {
        int port = server.port();
        return port < 0 ? Optional.empty() : Optional.of("http://127.0.0.1:" + port + "/");
    }
}
