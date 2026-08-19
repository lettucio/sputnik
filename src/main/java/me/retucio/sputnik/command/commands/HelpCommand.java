package me.retucio.sputnik.command.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import me.retucio.sputnik.command.Command;
import me.retucio.sputnik.command.CommandManager;
import me.retucio.sputnik.util.ChatUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

public class HelpCommand extends Command {

    public HelpCommand() {
        super("help", Component.translatable("sputnik.commands.help.desc").getString(), "?", "ayuda", "h");
    }

    @Override
    public void build(LiteralArgumentBuilder<SharedSuggestionProvider> builder) {
        builder.executes(ctx -> {
            for (Command command : CommandManager.commands) {
                ChatUtil.info(CommandManager.INSTANCE.getPrefix()
                        + ChatFormatting.BOLD + command.getName() + ": "
                        + ChatFormatting.RESET + ChatFormatting.GRAY + command.getDescription().getString());
            }
            return SUCCESS;
        });
    }
}
