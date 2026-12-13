package net.slopmonium.questcompanion.core.web;

import net.slopmonium.questcompanion.core.util.LogThrottle;

/**
 * Wraps an {@link ErrorReporter} so the same failure repeating on every poll is logged a few times, then about
 * once a minute with a count. Keyed by exception type and origin, not by the (unbounded) request path.
 */
public final class ThrottledErrorReporter implements ErrorReporter {

    private final ErrorReporter delegate;
    private final LogThrottle throttle;

    public ThrottledErrorReporter(ErrorReporter delegate, LogThrottle throttle) {
        this.delegate = delegate;
        this.throttle = throttle;
    }

    @Override
    public void report(String message, Throwable error) {
        LogThrottle.Decision decision = throttle.check(keyOf(message, error));
        if (decision.log()) {
            delegate.report(decision.suppressed() > 0
                    ? message + " (" + decision.suppressed() + " similar errors not logged)" : message, error);
        }
    }

    static String keyOf(String message, Throwable error) {
        String where = message;
        int colon = message.indexOf(':');
        if (colon > 0) where = message.substring(0, colon);
        StackTraceElement[] trace = error == null ? new StackTraceElement[0] : error.getStackTrace();
        String origin = trace.length > 0 ? trace[0].getClassName() + "#" + trace[0].getMethodName() : "";
        return where + "|" + (error == null ? "" : error.getClass().getName()) + "|" + origin;
    }
}
