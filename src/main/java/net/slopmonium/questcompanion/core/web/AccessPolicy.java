package net.slopmonium.questcompanion.core.web;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Decides who may talk to the companion server: browsers on this computer, and from those only
 * the companion page itself (or the user typing/bookmarking its URL).
 *
 * <ol>
 *   <li>The connection must come from loopback. The server also binds to 127.0.0.1, so this is defence in depth.</li>
 *   <li>The {@code Host} header must name this machine (blocks DNS rebinding).</li>
 *   <li>If the browser says where the request came from ({@code Sec-Fetch-Site}, {@code Origin}), it must be
 *       this same origin, so other websites cannot embed images, fetch data, or submit forms.</li>
 *   <li>State-changing actions must be POSTs carrying a same-origin {@code Origin} and a custom header,
 *       which cross-site pages cannot forge.</li>
 * </ol>
 */
public final class AccessPolicy {

    /** Custom header the page sends with actions. */
    public static final String ACTION_HEADER = "X-Quest-Companion";

    private static final Set<String> LOCAL_HOSTS = Set.of("127.0.0.1", "localhost", "[::1]");
    /** {@code none} = typed in the address bar / bookmark; {@code same-origin} = the companion page itself. */
    private static final Set<String> ALLOWED_FETCH_SITES = Set.of("same-origin", "none");

    private AccessPolicy() {
    }

    /** @return the refusal (status + code), or empty if the request may be served */
    public static Optional<Response> check(RequestFacts request, boolean action) {
        if (!request.loopbackPeer()) {
            return refuse(403, "not-local");
        }
        if (!isLocalHost(request.host())) {
            return refuse(403, "forbidden-host");
        }
        if (request.fetchSite() != null && !ALLOWED_FETCH_SITES.contains(lower(request.fetchSite()))) {
            return refuse(403, "cross-site");
        }
        if (request.origin() != null && !isSameOrigin(request.host(), request.origin())) {
            return refuse(403, "forbidden-origin");
        }
        String expectedMethod = action ? "POST" : "GET";
        if (!expectedMethod.equals(request.method())) {
            return refuse(405, action ? "post-only" : "get-only");
        }
        if (action && (request.origin() == null || !"1".equals(request.actionHeader()))) {
            return refuse(403, "forbidden-origin");
        }
        return Optional.empty();
    }

    static boolean isLocalHost(String hostHeader) {
        if (hostHeader == null) {
            return false;
        }
        String host = lower(hostHeader);
        int colon = host.lastIndexOf(':');
        if (colon > host.lastIndexOf(']')) {
            host = host.substring(0, colon);
        }
        return LOCAL_HOSTS.contains(host);
    }

    static boolean isSameOrigin(String hostHeader, String origin) {
        return hostHeader != null && lower(origin).equals("http://" + lower(hostHeader));
    }

    private static Optional<Response> refuse(int status, String code) {
        return Optional.of(Response.error(status, code));
    }

    private static String lower(String s) {
        return s.trim().toLowerCase(Locale.ROOT);
    }
}
