package net.slopmonium.questcompanion.core.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Text as Minecraft would draw it: styled spans, plus the plain string for searching, sorting and alt text.
 */
public record RichText(String plain, List<TextSpan> spans) {

    public static final RichText EMPTY = new RichText("", List.of());

    public static RichText plain(String text) {
        return text == null || text.isEmpty() ? EMPTY : new RichText(text, List.of(TextSpan.plain(text)));
    }

    /** Builds from spans, merging neighbours that share a style and dropping empty ones. */
    public static RichText of(List<TextSpan> spans) {
        List<TextSpan> merged = new ArrayList<>();
        StringBuilder plain = new StringBuilder();
        for (TextSpan span : spans) {
            if (span.text().isEmpty()) continue;
            plain.append(span.text());
            int last = merged.size() - 1;
            if (last >= 0 && merged.get(last).sameStyle(span)) {
                TextSpan prev = merged.get(last);
                merged.set(last, new TextSpan(prev.text() + span.text(), prev.color(), prev.bold(), prev.italic(),
                        prev.underlined(), prev.strikethrough(), prev.obfuscated()));
            } else {
                merged.add(span);
            }
        }
        return merged.isEmpty() ? EMPTY : new RichText(plain.toString(), List.copyOf(merged));
    }

    public boolean isBlank() {
        return plain.isBlank();
    }
}
