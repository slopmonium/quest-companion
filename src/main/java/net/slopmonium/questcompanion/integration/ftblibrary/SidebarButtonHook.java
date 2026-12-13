package net.slopmonium.questcompanion.integration.ftblibrary;

import dev.architectury.event.EventResult;
import dev.ftb.mods.ftblibrary.ui.CustomClickEvent;
import net.minecraft.resources.ResourceLocation;

/**
 * Handles the click of our inventory sidebar button. The button itself is declared in
 * {@code assets/questcompanion/sidebar_buttons.json} next to FTB Quests' book (group {@code ftblibrary:info});
 * FTB Library turns its {@code "click": "questcompanion:open"} into a {@link CustomClickEvent}.
 */
public final class SidebarButtonHook {

    public static final ResourceLocation OPEN = new ResourceLocation("questcompanion", "open");

    private SidebarButtonHook() {
    }

    public static void register(Runnable onClick) {
        CustomClickEvent.EVENT.register(event -> {
            if (OPEN.equals(event.id())) {
                onClick.run();
                return EventResult.interruptTrue();
            }
            return EventResult.pass();
        });
    }
}
