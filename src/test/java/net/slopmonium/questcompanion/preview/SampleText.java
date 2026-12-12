package net.slopmonium.questcompanion.preview;

import net.slopmonium.questcompanion.core.domain.RichText;
import net.slopmonium.questcompanion.core.domain.TextSpan;

import java.util.ArrayList;
import java.util.List;

/** Builds sample RichText from Minecraft-style § codes, so the preview shows coloured text like the game. */
final class SampleText {

    private static final String[] COLORS = {
            "#000000", "#0000aa", "#00aa00", "#00aaaa", "#aa0000", "#aa00aa", "#ffaa00", "#aaaaaa",
            "#555555", "#5555ff", "#55ff55", "#55ffff", "#ff5555", "#ff55ff", "#ffff55", "#ffffff"};

    private SampleText() {
    }

    static RichText mc(String text) {
        List<TextSpan> spans = new ArrayList<>();
        String color = null;
        boolean bold = false, italic = false, underline = false, strike = false, obf = false;
        StringBuilder run = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '§' && i + 1 < text.length()) {
                spans.add(new TextSpan(run.toString(), color, bold, italic, underline, strike, obf));
                run.setLength(0);
                char code = Character.toLowerCase(text.charAt(++i));
                int hex = Character.digit(code, 16);
                if (hex >= 0) {
                    color = COLORS[hex];
                    bold = italic = underline = strike = obf = false;
                } else switch (code) {
                    case 'l' -> bold = true;
                    case 'o' -> italic = true;
                    case 'n' -> underline = true;
                    case 'm' -> strike = true;
                    case 'k' -> obf = true;
                    case 'r' -> { color = null; bold = italic = underline = strike = obf = false; }
                    default -> { }
                }
            } else {
                run.append(c);
            }
        }
        spans.add(new TextSpan(run.toString(), color, bold, italic, underline, strike, obf));
        return RichText.of(spans);
    }
}
