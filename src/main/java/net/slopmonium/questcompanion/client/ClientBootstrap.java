package net.slopmonium.questcompanion.client;

import com.mojang.logging.LogUtils;
import net.slopmonium.questcompanion.client.live.CraftingStateWatcher;
import net.slopmonium.questcompanion.client.live.QuestAvailabilityWatcher;
import net.slopmonium.questcompanion.client.render.OffscreenPainter;
import net.slopmonium.questcompanion.client.render.PaintingImageSource;
import net.slopmonium.questcompanion.client.render.PngCache;
import net.slopmonium.questcompanion.client.render.WindowSpacePainter;
import net.slopmonium.questcompanion.core.session.SessionScoped;
import net.slopmonium.questcompanion.client.ui.CompanionCommand;
import net.slopmonium.questcompanion.client.ui.CompanionOpener;
import net.slopmonium.questcompanion.client.ui.OpenPageKey;
import net.slopmonium.questcompanion.core.concurrent.TaskRunner;
import net.slopmonium.questcompanion.core.live.LiveUpdateServer;
import net.slopmonium.questcompanion.core.port.ImageSource;
import net.slopmonium.questcompanion.core.port.QuestBookSource;
import net.slopmonium.questcompanion.core.port.RecipeFiller;
import net.slopmonium.questcompanion.core.port.RecipeSource;
import net.slopmonium.questcompanion.core.web.CompanionRoutes;
import net.slopmonium.questcompanion.core.web.CompanionWebServer;
import net.slopmonium.questcompanion.core.web.ErrorReporter;
import net.slopmonium.questcompanion.core.web.ThrottledErrorReporter;
import net.slopmonium.questcompanion.core.util.LogThrottle;
import net.slopmonium.questcompanion.client.stack.AutocraftLookup;
import net.slopmonium.questcompanion.integration.ae2.Ae2Integration;
import net.slopmonium.questcompanion.integration.emi.EmiIntegration;
import net.slopmonium.questcompanion.integration.ftblibrary.SidebarButtonHook;
import net.slopmonium.questcompanion.integration.emi.EmiReloadWatcher;
import net.slopmonium.questcompanion.integration.ftbquests.FtbQuestsIntegration;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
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
        AutocraftLookup autocraft = ModList.get().isLoaded(Ae2Integration.MOD_ID) ? Ae2Integration.autocraftLookup() : AutocraftLookup.NONE;
        EmiIntegration emi = new EmiIntegration(LOG, autocraft);
        FtbQuestsIntegration ftb = new FtbQuestsIntegration(emi.stackCatalog());
        PngCache imageCache = new PngCache(IMAGE_CACHE_BYTES);

        // Adapters assume the game thread; the proxies make that true for calls from HTTP threads.
        QuestBookSource quests = confine(QuestBookSource.class, ftb.questBook(), gameThread);
        RecipeSource recipes = confine(RecipeSource.class, emi.recipeSource(), gameThread);
        RecipeFiller filler = confine(RecipeFiller.class, emi.recipeFiller(), gameThread);
        ImageSource images = confine(ImageSource.class,
                new PaintingImageSource(List.of(ftb.paintings(), emi.paintings()), new OffscreenPainter(), new WindowSpacePainter(), imageCache), gameThread);

        ErrorReporter errors = new ThrottledErrorReporter(LOG::error, new LogThrottle(3, 60_000));
        LiveUpdateServer live = new LiveUpdateServer(errors);
        CompanionWebServer server = CompanionRoutes.install(new CompanionWebServer(errors), quests, recipes, filler, images, live::port);
        CompanionService service = new CompanionService(server, live, LOG);
        // Watchers run on the game thread, so they use the unproxied adapters.
        CraftingStateWatcher craftingWatcher = new CraftingStateWatcher(emi.craftingStateProbe(), live);
        QuestAvailabilityWatcher worldWatcher = new QuestAvailabilityWatcher(ftb.questBook(), live);

        List<SessionScoped> sessionState = new ArrayList<>(emi.sessionState());
        sessionState.add(imageCache);
        SessionReset sessionReset = new SessionReset(sessionState);
        List<SessionScoped> recipeState = new ArrayList<>(emi.recipeState());
        recipeState.add(imageCache);
        EmiReloadWatcher emiReloadWatcher = new EmiReloadWatcher(recipeState);
        CompanionOpener opener = new CompanionOpener(service);
        OpenPageKey openKey = new OpenPageKey(opener);
        SidebarButtonHook.register(opener::open);
        CompanionCommand command = new CompanionCommand(service);

        modBus.addListener((FMLClientSetupEvent event) -> {
            if (CompanionConfig.ENABLED.get()) {
                service.start(CompanionConfig.PORT.get(), CompanionConfig.LIVE_PORT.get());
            }
        });
        modBus.addListener(openKey::onRegister);

        MinecraftForge.EVENT_BUS.addListener(openKey::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(craftingWatcher::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(worldWatcher::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(emiReloadWatcher::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(command::onRegister);
        MinecraftForge.EVENT_BUS.addListener(sessionReset::onLoggingOut);
        MinecraftForge.EVENT_BUS.addListener((GameShuttingDownEvent event) -> service.stop());
    }
}
