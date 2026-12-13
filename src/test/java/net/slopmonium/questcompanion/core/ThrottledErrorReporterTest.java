package net.slopmonium.questcompanion.core;

import net.slopmonium.questcompanion.core.util.LogThrottle;
import net.slopmonium.questcompanion.core.web.ThrottledErrorReporter;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ThrottledErrorReporterTest {

    @Test
    void sameFailureOnDifferentPathsIsThrottledTogether() {
        List<String> logged = new ArrayList<>();
        ThrottledErrorReporter r = new ThrottledErrorReporter((m, e) -> logged.add(m), new LogThrottle(3, 60_000, () -> 0));
        IllegalStateException boom = new IllegalStateException("x");
        for (int i = 0; i < 5_000; i++) r.report("Request failed: /api/quest/" + i, boom);
        assertEquals(3, logged.size());
    }
}
