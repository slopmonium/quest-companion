package net.slopmonium.questcompanion.client;

import com.mojang.logging.LogUtils;
import net.slopmonium.questcompanion.client.render.OffscreenPainter;
import net.slopmonium.questcompanion.client.render.PaintingImageSource;
import net.slopmonium.questcompanion.client.render.PngCache;
import net.slopmonium.questcompanion.client.session.SessionReset;
import net.slopmonium.questcompanion.client.session.SessionScoped;
import net.slopmonium.questcompanion.client.ui.CompanionCommand;
import net.slopmonium.questcompanion.client.ui.OpenPageKey;
import net.slopmonium.questcompanion.core.concurrent.TaskRunner;
import net.slopmonium.questcompanion.core.port.ImageSource;
import net.slopmonium.questcompanion.core.port.QuestBookSource;
import net.slopmonium.questcompanion.core.port.RecipeFiller;
import net.slopmonium.questcompanion.core.port.RecipeSource;
import net.slopmonium.questcompanion.core.web.CompanionRoutes;
import net.slopmonium.questcompanion.core.web.CompanionWebServer;
import net.slopmonium.questcompanion.integration.emi.EmiIntegration;
import net.slopmonium.questcompanion.integration.ftbquests.FtbQuestsIntegration;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.event.GameShuttingDownEvent;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

import static net.slopmonium.questcompanion.core.concurrent.ThreadConfinement.confine;

/**
 * Composition root: the only class that knows every concrete type. It builds the object graph
 * and connects it to Forge's events; everything else depends on interfaces only.
 */
public final class ClientBootstrap {

    private static final Logger LOG = LogUtils.getLogger();
    private static final long IMAGE_CACHE_BYTES = 64L * 1024 * 1024;

    private ClientBootstrap() {
    }

    public static void register(IEventBus modBus) {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, CompanionConfig.SPEC);

        TaskRunner gameThread = new GameThreadRunner();
        EmiIntegration emi = new EmiIntegration(LOG);
        FtbQuestsIntegration ftb = new FtbQuestsIntegration(emi.stackCatalog());
        PngCache imageCache = new PngCache(IMAGE_CACHE_BYTES);

        // Adapters assume the game thread; the proxies make that true for calls from HTTP threads.
        QuestBookSource quests = confine(QuestBookSource.class, ftb.questBook(), gameThread);
        RecipeSource recipes = confine(RecipeSource.class, emi.recipeSource(), gameThread);
        RecipeFiller filler = confine(RecipeFiller.class, emi.recipeFiller(), gameThread);
        ImageSource images = confine(ImageSource.class,
                new PaintingImageSource(List.of(ftb.paintings(), emi.paintings()), new OffscreenPainter(), imageCache), gameThread);

        CompanionWebServer server = CompanionRoutes.install(new CompanionWebServer(LOG::error), quests, recipes, filler, images);
        CompanionService service = new CompanionService(server, LOG);

        List<SessionScoped> sessionState = new ArrayList<>(emi.sessionState());
        sessionState.add(imageCache);
        SessionReset sessionReset = new SessionReset(sessionState);
        OpenPageKey openKey = new OpenPageKey(service);
        CompanionCommand command = new CompanionCommand(service);

        modBus.addListener((FMLClientSetupEvent event) -> {
            if (CompanionConfig.ENABLED.get()) {
                service.start(CompanionConfig.PORT.get());
            }
        });
        modBus.addListener(openKey::onRegister);

        MinecraftForge.EVENT_BUS.addListener(openKey::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(command::onRegister);
        MinecraftForge.EVENT_BUS.addListener(sessionReset::onLoggingOut);
        MinecraftForge.EVENT_BUS.addListener((GameShuttingDownEvent event) -> service.stop());
    }
}
