package net.slopmonium.questcompanion.core.web;

/**
 * The parts of an incoming HTTP request that decide whether it may be served.
 * Plain data so {@link AccessPolicy} can be tested without sockets.
 *
 * @param loopbackPeer  the TCP connection came from this machine
 * @param method        HTTP method
 * @param host          {@code Host} header, may be null
 * @param origin        {@code Origin} header, may be null (browsers omit it on simple GETs)
 * @param fetchSite     {@code Sec-Fetch-Site} header, may be null (non-browser clients, old browsers)
 * @param actionHeader  value of {@link AccessPolicy#ACTION_HEADER}, may be null
 */
public record RequestFacts(boolean loopbackPeer, String method, String host, String origin, String fetchSite, String actionHeader) {
}
