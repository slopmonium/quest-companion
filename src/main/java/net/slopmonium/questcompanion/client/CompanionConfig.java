package net.slopmonium.questcompanion.client;

import net.minecraftforge.common.ForgeConfigSpec;

/** Client config ({@code config/questcompanion-client.toml}). */
public final class CompanionConfig {

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.IntValue PORT;
    public static final ForgeConfigSpec.IntValue LIVE_PORT;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        ENABLED = builder.comment("Start the local web server when the game starts.")
                .define("enabled", true);
        PORT = builder.comment("Port for http://127.0.0.1:<port>/. Only reachable from this computer.")
                .defineInRange("port", 8765, 1024, 65535);
        LIVE_PORT = builder.comment("Port for instant updates over a websocket (ws://127.0.0.1:<livePort>/live).",
                        "0 turns them off; the page then refreshes every few seconds instead.")
                .defineInRange("livePort", 8766, 0, 65535);
        SPEC = builder.build();
    }

    private CompanionConfig() {
    }
}
