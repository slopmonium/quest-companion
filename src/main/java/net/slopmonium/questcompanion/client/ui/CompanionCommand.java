package net.slopmonium.questcompanion.client.ui;

import com.mojang.brigadier.Command;
import net.slopmonium.questcompanion.client.CompanionService;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;

/** Client-side {@code /questcompanion}: prints a clickable link to the companion page. */
public final class CompanionCommand {

    private final CompanionService service;

    public CompanionCommand(CompanionService service) {
        this.service = service;
    }

    public void onRegister(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("questcompanion").executes(ctx -> {
            Component message = service.url()
                    .<Component>map(url -> Component.literal("Quest Companion: ").append(Component.literal(url)
                            .withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA).withUnderlined(true)
                                    .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url)))))
                    .orElseGet(() -> Component.translatable("questcompanion.message.not_running"));
            ctx.getSource().sendSuccess(() -> message, false);
            return Command.SINGLE_SUCCESS;
        }));
    }
}
