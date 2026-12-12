package net.slopmonium.questcompanion.core.concurrent;

import java.util.function.Supplier;

/** Runs work on a specific thread (for us: Minecraft's client/render thread) and waits for the result. */
@FunctionalInterface
public interface TaskRunner {

    <T> T call(Supplier<T> task);
}
