package net.slopmonium.questcompanion.core.web;

/** Where the web layer reports unexpected failures (wired to the mod logger by the bootstrap). */
@FunctionalInterface
public interface ErrorReporter {

    void report(String message, Throwable error);
}
