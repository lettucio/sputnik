package me.retucio.sputnik.command.commands;

import com.github.retucio.neutrino.EventListener;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import me.retucio.sputnik.command.Command;
import me.retucio.sputnik.command.args.EntityArgumentType;
import me.retucio.sputnik.event.input.KeyEvent;
import me.retucio.sputnik.util.EntityUtil;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.world.entity.Entity;
import com.mojang.blaze3d.platform.InputConstants;

import java.awt.*;

public class SpectateCommand extends Command {

    public SpectateCommand() {
        super("espectar", "sputnik.commands.spectate.desc", "spectate", "spec");
    }

    @Override
    public void build(LiteralArgumentBuilder<SharedSuggestionProvider> builder) {
        builder
                .executes(ctx -> {
                    mc.execute(() -> {
                        Entity target = EntityUtil.getEntityPlayerIsLookingAt();
                        if (target != null)
                            mc.setCameraEntity(target);
                    });
                    return SUCCESS;
                })
                .then(argument("entidad", EntityArgumentType.INSTANCE)
                        .executes(ctx -> {
                            Entity entity = EntityArgumentType.get(ctx, "entidad");
                            if (mc.player != null && entity != null) {
                                mc.setCameraEntity(entity);
                            }
                            return SUCCESS;
                        })
                );
    }

    @EventListener
    public void onKey(KeyEvent event) {
        if (mc.getCameraEntity() != mc.player && mc.gui.screen() == null
                && event.getKey() == InputConstants.KEY_ESCAPE && event.getAction() != InputConstants.RELEASE ) {
            event.cancel();
            mc.setCameraEntity(mc.player);
        }
    }
}