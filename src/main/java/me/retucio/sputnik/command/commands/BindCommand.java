package me.retucio.sputnik.command.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import me.retucio.sputnik.command.Command;
import me.retucio.sputnik.command.args.ModuleArgumentType;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.settings.KeySetting;
import me.retucio.sputnik.ui.widgets.panels.settings.ClientSettingsPanel;
import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.KeyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

// asignar una tecla a un módulo, lógica similar a BindButton
public class BindCommand extends Command {

    private static Module listeningModule = null;

    public BindCommand() {
        super("bind",  Component.translatable("sputnik.commands.bind.desc").getString(), "keybind", "kb", "tecla");
    }

    @Override
    public void build(LiteralArgumentBuilder<SharedSuggestionProvider> builder) {
        builder
                .then(argument("módulo", ModuleArgumentType.INSTANCE)
                        .executes(ctx -> {
                            Module module = ctx.getArgument("módulo", Module.class);
                            listeningModule = module;
                            ChatUtil.info(Component.translatable("sputnik.commands.bind.presskey", ChatFormatting.GREEN + module.getDisplayName()));
                            return SUCCESS;
                        })
                        .then(literal("reset").executes(ctx -> {
                            Module module = ctx.getArgument("módulo", Module.class);
                            module.getBind().reset();
                            ChatUtil.info(Component.translatable("sputnik.commands.bind.keyreset",
                                    ChatFormatting.GREEN + module.getDisplayName(),
                                    ChatFormatting.AQUA + KeyUtil.getKeyName(module.getKey())
                            ));
                            return SUCCESS;
                        }))
                );
    }

    public static boolean onKeyPress(int key) {
        if (listeningModule == null) return false;
        KeySetting bind = listeningModule.getBind();

        // solo hay que avisar de que la tecla está cogida cuando NO se permiten teclas repetidas.
        // antes esto entraba con multipleKeybinds activado y luego comprobaba !allowMultiple con el
        // mismo valor, así que nunca se llegaba a avisar
        if (!ClientSettingsPanel.clientSettings.multipleKeybinds.getValue()) {
            List<KeyMapping> keys = new ArrayList<>(List.of(mc.options.keyMappings));
            keys.removeAll(List.of(mc.options.debugKeys));

            for (KeyMapping kb : keys) {
                if (kb.matches(new KeyEvent(key, 0, 0))) {
                    // la comilla iba dentro del I18n.get, así que buscaba una clave inexistente
                    ChatUtil.warn(Component.translatable("sputnik.commands.bind.keytaken",
                            ChatFormatting.GREEN + "\"" + I18n.get(kb.getName()) + "\""));
                    listeningModule = null;
                    return true;
                }
            }
        }

        if (bind != null) bind.setValue(key);

        ChatUtil.info(Component.translatable("sputnik.commands.bind.keybound",
                ChatFormatting.AQUA + KeyUtil.getKeyName(key) + ChatFormatting.RESET,
                ChatFormatting.GREEN + listeningModule.getDisplayName()
        ));

        listeningModule = null;
        return true;
    }
}
