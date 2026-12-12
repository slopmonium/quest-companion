package net.slopmonium.questcompanion;

import net.slopmonium.questcompanion.client.ClientBootstrap;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge entry point. Does nothing on a dedicated server: this mod is client-only. */
@Mod(QuestCompanionMod.MOD_ID)
public final class QuestCompanionMod {

    public static final String MOD_ID = "questcompanion";

    public QuestCompanionMod() {
        if (FMLEnvironment.dist.isClient()) {
            ClientBootstrap.register(FMLJavaModLoadingContext.get().getModEventBus());
        }
    }
}
