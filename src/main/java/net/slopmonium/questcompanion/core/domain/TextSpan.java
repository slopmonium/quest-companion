package net.slopmonium.questcompanion.core.domain;

/**
 * A run of text with one Minecraft style. {@code color} is {@code #rrggbb}, or null to inherit.
 * {@code obfuscated} is Minecraft's "magic" text (the {@code §k} code).
 */
public record TextSpan(String text, String color, boolean bold, boolean italic, boolean underlined,
                       boolean strikethrough, boolean obfuscated) {

    public static TextSpan plain(String text) {
        return new TextSpan(text, null, false, false, false, false, false);
    }

    public boolean sameStyle(TextSpan other) {
        return java.util.Objects.equals(color, other.color) && bold == other.bold && italic == other.italic
                && underlined == other.underlined && strikethrough == other.strikethrough && obfuscated == other.obfuscated;
    }
}
