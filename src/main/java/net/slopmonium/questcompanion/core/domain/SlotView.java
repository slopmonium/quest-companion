package net.slopmonium.questcompanion.core.domain;

import java.util.List;

/** A slot inside a recipe image. {@code role} is "input" or "output". */
public record SlotView(int x, int y, int width, int height, String role, List<StackRef> options) {
}
