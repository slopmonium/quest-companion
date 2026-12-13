package net.slopmonium.questcompanion.client;

import net.slopmonium.questcompanion.core.concurrent.TaskRunner;
import net.minecraft.client.Minecraft;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/** Runs tasks on Minecraft's client thread (which is also the render thread), between frames. */
public final class GameThreadRunner implements TaskRunner {

    private static final long TIMEOUT_SECONDS = 10;

    @Override
    public <T> T call(Supplier<T> task) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isSameThread()) {
            return task.get();
        }
        CompletableFuture<T> future = mc.submit(task);
        try {
            return future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted waiting for the game thread", e);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException re) throw re;
            throw new IllegalStateException(e.getCause());
        } catch (TimeoutException e) {
            // Don't let work for a request nobody waits for any more pile up while the game is busy.
            future.cancel(false);
            throw new IllegalStateException("Game thread did not answer within " + TIMEOUT_SECONDS + "s", e);
        }
    }
}
