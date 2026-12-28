package me.retucio.sputnik.command.commands;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import me.retucio.sputnik.command.Command;
import me.retucio.sputnik.command.args.ModuleArgumentType;
import me.retucio.sputnik.ui.screen.ClickGui;
import me.retucio.sputnik.ui.widgets.panels.SettingsPanel;
import net.minecraft.commands.suggestions.SuggestionContext;
import me.retucio.sputnik.module.Module;

public class ConfigCommand extends Command {

    public ConfigCommand() {
        super("config", "sputnik.commands.config.desc", "ajustes", "settings");
    }

    @Override
    public void build(LiteralArgumentBuilder<SuggestionContext> builder) {
        builder
                .then(argument("módulo", ModuleArgumentType.INSTANCE)
                        .executes(ctx -> {
                            mc.execute(() -> openSf(ctx));
                            return SUCCESS;
                        })
                        .then(argument("x", IntegerArgumentType.integer())
                                .then(argument("y", IntegerArgumentType.integer())
                                        .executes(ctx -> {
                                            mc.execute(() -> openSfWithPos(ctx,
                                                    ctx.getArgument("x", Integer.class),
                                                    ctx.getArgument("y", Integer.class)));
                                            return SUCCESS;
                                        })
                                )
                        )
                );
    }


    private void openSf(CommandContext<SuggestionContext> ctx) {
        Module module = ctx.getArgument("módulo", Module.class);
        mc.gui.setScreen(ClickGui.INSTANCE);

        if (ClickGui.INSTANCE.isSettingsPanelOpen(module)) return;

        SettingsPanel sf = ClickGui.INSTANCE.getSettingsPanelOfModule(module);
        int x = mc.getWindow().getGuiScaledWidth() / 2 - sf.getW() / 2;
        int y = 67;

        ClickGui.INSTANCE.openSettingsPanel(module, x, y);
    }

    private void openSfWithPos(CommandContext<SuggestionContext> ctx, int x, int y) {
        Module module = ctx.getArgument("módulo", Module.class);
        mc.gui.setScreen(ClickGui.INSTANCE);

        if (ClickGui.INSTANCE.isSettingsPanelOpen(module)) {
            SettingsPanel sf = ClickGui.INSTANCE.getSettingsPanelOfModule(module);
            sf.setX(x);
            sf.setY(y);
        }

        ClickGui.INSTANCE.openSettingsPanel(module, x, y);
    }
}
