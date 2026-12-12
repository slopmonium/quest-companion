package net.slopmonium.questcompanion.core;

import net.slopmonium.questcompanion.core.web.AccessPolicy;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LiveSocketPolicyTest {

    private static String check(boolean loopback, String host, String origin) {
        return AccessPolicy.checkLiveSocket(loopback, host, origin, 8765).orElse("ok");
    }

    @Test
    void acceptsOnlyTheCompanionPageOrigin() {
        assertEquals("ok", check(true, "127.0.0.1:8766", "http://127.0.0.1:8765"));
        assertEquals("ok", check(true, "localhost:8766", "http://localhost:8765"));
        assertEquals("ok", check(true, "[::1]:8766", "http://[::1]:8765"));
    }

    @Test
    void refusesEverythingElse() {
        assertEquals("not-local", check(false, "127.0.0.1:8766", "http://127.0.0.1:8765"));
        assertEquals("forbidden-host", check(true, "evil.example:8766", "http://127.0.0.1:8765"));
        assertEquals("missing-origin", check(true, "127.0.0.1:8766", null));
        assertEquals("forbidden-origin", check(true, "127.0.0.1:8766", "https://evil.example"));
        assertEquals("forbidden-origin", check(true, "127.0.0.1:8766", "http://127.0.0.1:9999"));
        assertEquals("forbidden-origin", check(true, "127.0.0.1:8766", "http://localhost:8765.evil.example"));
        assertEquals("forbidden-origin", check(true, "127.0.0.1:8766", "null"));
    }
}
