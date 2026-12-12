package net.slopmonium.questcompanion.core;

import net.slopmonium.questcompanion.core.web.AccessPolicy;
import net.slopmonium.questcompanion.core.web.RequestFacts;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AccessPolicyTest {

    private static final String HOST = "127.0.0.1:8765";
    private static final String SELF = "http://127.0.0.1:8765";

    private static int read(RequestFacts f) {
        return AccessPolicy.check(f, false).map(r -> r.status()).orElse(200);
    }

    private static int act(RequestFacts f) {
        return AccessPolicy.check(f, true).map(r -> r.status()).orElse(200);
    }

    @Test
    void servesTheUserTypingTheUrlAndThePageItself() {
        assertEquals(200, read(new RequestFacts(true, "GET", HOST, null, "none", null)));
        assertEquals(200, read(new RequestFacts(true, "GET", "localhost:8765", null, "same-origin", null)));
        assertEquals(200, read(new RequestFacts(true, "GET", HOST, SELF, "same-origin", null)));
        assertEquals(200, read(new RequestFacts(true, "GET", "[::1]:8765", null, null, null)));
    }

    @Test
    void refusesOtherMachines() {
        assertEquals(403, read(new RequestFacts(false, "GET", HOST, null, "none", null)));
    }

    @Test
    void refusesForeignHostNamesToStopDnsRebinding() {
        assertEquals(403, read(new RequestFacts(true, "GET", "evil.example:8765", null, null, null)));
        assertEquals(403, read(new RequestFacts(true, "GET", null, null, null, null)));
    }

    @Test
    void refusesOtherWebsitesInTheSameBrowser() {
        // <img src="http://127.0.0.1:8765/img/..."> or fetch() from another site
        assertEquals(403, read(new RequestFacts(true, "GET", HOST, null, "cross-site", null)));
        assertEquals(403, read(new RequestFacts(true, "GET", HOST, null, "same-site", null)));
        assertEquals(403, read(new RequestFacts(true, "GET", HOST, "https://evil.example", null, null)));
        // Same host but a different port is a different origin.
        assertEquals(403, read(new RequestFacts(true, "GET", HOST, "http://127.0.0.1:9999", null, null)));
    }

    @Test
    void actionsNeedPostSameOriginAndCustomHeader() {
        assertEquals(200, act(new RequestFacts(true, "POST", HOST, SELF, "same-origin", "1")));
        assertEquals(405, act(new RequestFacts(true, "GET", HOST, SELF, "same-origin", "1")));
        assertEquals(403, act(new RequestFacts(true, "POST", HOST, null, null, "1")));
        assertEquals(403, act(new RequestFacts(true, "POST", HOST, SELF, "same-origin", null)));
        assertEquals(403, act(new RequestFacts(true, "POST", HOST, "https://evil.example", "cross-site", "1")));
        assertEquals(405, read(new RequestFacts(true, "POST", HOST, SELF, "same-origin", null)));
    }
}
