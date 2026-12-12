package net.slopmonium.questcompanion.core.web;

/** A single read-only route. Pure function of the request: no HTTP plumbing. */
@FunctionalInterface
public interface Endpoint {

    Response handle(Request request);
}
