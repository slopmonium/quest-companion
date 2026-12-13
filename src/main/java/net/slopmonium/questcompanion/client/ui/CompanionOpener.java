package net.slopmonium.questcompanion.client.ui;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.slopmonium.questcompanion.client.CompanionService;

/** Opens the companion page in the system browser (through the portal under Flatpak) and says so in-game. */
public final class CompanionOpener {

    private final CompanionService service;

    public CompanionOpener(CompanionService service) {
        this.service = service;
    }

    public void open() {
        var player = Minecraft.getInstance().player;
        service.url().ifPresentOrElse(url -> {
            Util.getPlatform().openUri(url);
            if (player != null) player.displayClientMessage(Component.translatable("questcompanion.message.opened", url), true);
        }, () -> {
            if (player != null) player.displayClientMessage(Component.translatable("questcompanion.message.not_running"), false);
        });
    }
}
