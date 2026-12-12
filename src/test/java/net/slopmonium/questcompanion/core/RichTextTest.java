package net.slopmonium.questcompanion.core;

import net.slopmonium.questcompanion.core.domain.RichText;
import net.slopmonium.questcompanion.core.domain.TextSpan;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RichTextTest {

    private static TextSpan colored(String text, String color) {
        return new TextSpan(text, color, false, false, false, false, false);
    }

    @Test
    void mergesNeighboursWithTheSameStyleAndDropsEmptyRuns() {
        RichText text = RichText.of(List.of(colored("Ste", "#ffaa00"), colored("", null), colored("el", "#ffaa00"), colored(" Ingot", null)));
        assertEquals("Steel Ingot", text.plain());
        assertEquals(2, text.spans().size());
        assertEquals("Steel", text.spans().get(0).text());
        assertEquals("#ffaa00", text.spans().get(0).color());
    }

    @Test
    void plainAndEmpty() {
        assertEquals(RichText.EMPTY, RichText.plain(""));
        assertEquals(RichText.EMPTY, RichText.of(List.of()));
        assertEquals("x", RichText.plain("x").spans().get(0).text());
    }
}
