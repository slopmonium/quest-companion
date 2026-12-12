package net.slopmonium.questcompanion.core;

import net.slopmonium.questcompanion.core.concurrent.TaskRunner;
import net.slopmonium.questcompanion.core.concurrent.ThreadConfinement;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ThreadConfinementTest {

    public interface Port {
        String whereAmI();

        void fail();
    }

    @Test
    void runsEveryCallOnTheRunnerThreadAndRethrows() throws Exception {
        ExecutorService game = Executors.newSingleThreadExecutor(r -> new Thread(r, "game"));
        try {
            TaskRunner runner = new TaskRunner() {
                @Override
                public <T> T call(Supplier<T> task) {
                    try {
                        return game.submit(task::get).get();
                    } catch (java.util.concurrent.ExecutionException e) {
                        throw (RuntimeException) e.getCause();
                    } catch (InterruptedException e) {
                        throw new IllegalStateException(e);
                    }
                }
            };
            Port port = ThreadConfinement.confine(Port.class, new Port() {
                public String whereAmI() { return Thread.currentThread().getName(); }
                public void fail() { throw new UnsupportedOperationException("boom"); }
            }, runner);

            assertEquals("game", port.whereAmI());
            assertThrows(UnsupportedOperationException.class, port::fail);
        } finally {
            game.shutdownNow();
        }
    }
}
