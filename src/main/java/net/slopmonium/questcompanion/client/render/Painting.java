package net.slopmonium.questcompanion.client.render;

import net.minecraft.client.gui.GuiGraphics;

/** Something that can draw itself into a {@code width}x{@code height} GUI-pixel area at (0,0). */
public interface Painting {

    int width();

    int height();

    void paint(GuiGraphics graphics);

    /** ARGB background to clear to; 0 means transparent. */
    default int background() {
        return 0;
    }
}
