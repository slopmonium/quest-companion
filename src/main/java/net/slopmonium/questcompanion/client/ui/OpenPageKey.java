package net.slopmonium.questcompanion.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;

/** Keybind (unbound by default, set it in Controls) that opens the companion page in your browser. */
public final class OpenPageKey {

    private final KeyMapping key = new KeyMapping("key.questcompanion.open_browser", InputConstants.UNKNOWN.getValue(), "key.categories.questcompanion");
    private final CompanionOpener opener;

    public OpenPageKey(CompanionOpener opener) {
        this.opener = opener;
    }

    public void onRegister(RegisterKeyMappingsEvent event) {
        event.register(key);
    }

    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (key.consumeClick()) {
            opener.open();
        }
    }
}
