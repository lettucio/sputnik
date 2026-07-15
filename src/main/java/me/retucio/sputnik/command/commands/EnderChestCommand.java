package me.retucio.sputnik.command.commands;

import com.github.retucio.neutrino.EventListener;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import me.retucio.sputnik.command.Command;
import me.retucio.sputnik.event.TickEvent;
import me.retucio.sputnik.ui.screen.PreviewScreen;
import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.InventoryUtil;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

// accede a los contenidos de tu enderchest
public class EnderChestCommand extends Command {

    private boolean shouldOpenEchest = false;

    public EnderChestCommand() {
        super("echest", Component.translatable("sputnik.commands.echest.desc").getString(), "ec", "enderchest");
    }

    @Override
    public void build(LiteralArgumentBuilder<SharedSuggestionProvider> builder) {
        builder.executes(ctx -> {
            mc.execute(() -> {
                if (mc.player == null) return;
                if (InventoryUtil.getEchestInv() == null) {
                    ChatUtil.warn(Component.translatable( "sputnik.commands.echest.openfirst"));
                    return;
                }

                shouldOpenEchest = true;
            });

            return SUCCESS;
        });
    }

    @EventListener
    public void onTick(TickEvent.Post event) {
        if (shouldOpenEchest) {
            shouldOpenEchest = false;
            if (InventoryUtil.getEchestInv() != null)
                mc.gui.setScreen(new PreviewScreen(InventoryUtil.getEchestInv(), null));
        }
    }
}