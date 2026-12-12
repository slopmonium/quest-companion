package net.slopmonium.questcompanion.core.live;

/**
 * A push notification for the page. The page reacts by re-fetching what it shows.
 *
 * @param type   {@code crafting} (open screen or its contents changed), {@code world} (joined/left a world)
 * @param target title of the open container screen for {@code crafting}, else null
 */
public record LiveEvent(String type, String target) {

    public static LiveEvent crafting(String target) {
        return new LiveEvent("crafting", target);
    }

    public static LiveEvent world() {
        return new LiveEvent("world", null);
    }
}
