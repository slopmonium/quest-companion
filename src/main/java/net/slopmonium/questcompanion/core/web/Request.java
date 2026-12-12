package net.slopmonium.questcompanion.core.web;

import java.util.Map;
import java.util.OptionalInt;

/**
 * An already-parsed GET request.
 *
 * @param tail  the decoded path after the endpoint's prefix, e.g. {@code "abc"} for {@code /api/quest/abc}
 * @param query decoded query parameters (last value wins)
 */
public record Request(String tail, Map<String, String> query) {

    public String param(String name, String fallback) {
        String value = query.get(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    public OptionalInt intParam(String name) {
        try {
            String value = query.get(name);
            return value == null ? OptionalInt.empty() : OptionalInt.of(Integer.parseInt(value.trim()));
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }
}
