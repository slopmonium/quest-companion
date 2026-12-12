package net.slopmonium.questcompanion.client.text;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.StringDecomposer;
import net.minecraft.world.item.ItemStack;
import net.slopmonium.questcompanion.core.domain.RichText;
import net.slopmonium.questcompanion.core.domain.TextSpan;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Converts Minecraft text to {@link RichText}, keeping colours and formatting.
 * Uses the same parser as the game's font renderer, so both component styles and legacy
 * {@code §} codes inside strings come out exactly as they look in-game.
 */
public final class RichTexts {

    private RichTexts() {
    }

    public static RichText of(Component component) {
        if (component == null) {
            return RichText.EMPTY;
        }
        List<TextSpan> spans = new ArrayList<>();
        component.visit((style, text) -> {
            StringBuilder run = new StringBuilder();
            Style[] runStyle = {null};
            StringDecomposer.iterateFormatted(text, style, (index, charStyle, codePoint) -> {
                if (runStyle[0] != null && !runStyle[0].equals(charStyle)) {
                    spans.add(span(run.toString(), runStyle[0]));
                    run.setLength(0);
                }
                runStyle[0] = charStyle;
                run.appendCodePoint(codePoint);
                return true;
            });
            if (run.length() > 0) {
                spans.add(span(run.toString(), runStyle[0]));
            }
            return Optional.empty();
        }, Style.EMPTY);
        return RichText.of(spans);
    }

    /** An item's name the way its tooltip shows it: rarity colour, and italics for renamed items. */
    public static RichText itemName(ItemStack stack) {
        MutableComponent name = Component.empty().append(stack.getHoverName()).withStyle(stack.getRarity().getStyleModifier());
        if (stack.hasCustomHoverName()) {
            name.withStyle(ChatFormatting.ITALIC);
        }
        return of(name);
    }

    private static TextSpan span(String text, Style style) {
        TextColor color = style.getColor();
        String hex = color == null ? null : String.format("#%06x", color.getValue() & 0xFFFFFF);
        return new TextSpan(text, hex, style.isBold(), style.isItalic(), style.isUnderlined(), style.isStrikethrough(), style.isObfuscated());
    }
}
