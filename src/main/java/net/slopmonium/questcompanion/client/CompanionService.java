package net.slopmonium.questcompanion.client;

import net.slopmonium.questcompanion.core.web.CompanionWebServer;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.Optional;

/** Starts/stops the web server and knows its URL. */
public final class CompanionService {

    private final CompanionWebServer server;
    private final Logger log;

    public CompanionService(CompanionWebServer server, Logger log) {
        this.server = server;
        this.log = log;
    }

    public void start(int port) {
        try {
            server.start(port);
            log.info("Quest Companion is serving on {}", url().orElse("?"));
        } catch (IOException e) {
            log.error("Quest Companion could not listen on port {} (is it in use? change it in questcompanion-client.toml)", port, e);
        }
    }

    public void stop() {
        server.stop();
    }

    public Optional<String> url() {
        int port = server.port();
        return port < 0 ? Optional.empty() : Optional.of("http://127.0.0.1:" + port + "/");
    }
}
