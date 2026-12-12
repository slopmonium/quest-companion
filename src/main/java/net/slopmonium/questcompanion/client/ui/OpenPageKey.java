package net.slopmonium.questcompanion.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import net.slopmonium.questcompanion.client.CompanionService;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;

/** Keybind (unbound by default, set it in Controls) that opens the companion page in your browser. */
public final class OpenPageKey {

    private final KeyMapping key = new KeyMapping("key.questcompanion.open_browser", InputConstants.UNKNOWN.getValue(), "key.categories.questcompanion");
    private final CompanionService service;

    public OpenPageKey(CompanionService service) {
        this.service = service;
    }

    public void onRegister(RegisterKeyMappingsEvent event) {
        event.register(key);
    }

    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (key.consumeClick()) {
            open();
        }
    }

    private void open() {
        var player = Minecraft.getInstance().player;
        service.url().ifPresentOrElse(url -> {
            Util.getPlatform().openUri(url);
            if (player != null) player.displayClientMessage(Component.translatable("questcompanion.message.opened", url), true);
        }, () -> {
            if (player != null) player.displayClientMessage(Component.translatable("questcompanion.message.not_running"), false);
        });
    }
}
