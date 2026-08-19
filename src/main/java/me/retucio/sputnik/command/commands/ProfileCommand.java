package me.retucio.sputnik.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import me.retucio.sputnik.command.Command;
import me.retucio.sputnik.config.ConfigManager;
import me.retucio.sputnik.config.ProfileManager;
import me.retucio.sputnik.util.ChatUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.List;


public class ProfileCommand extends Command {

    private static final SuggestionProvider<SharedSuggestionProvider> PROFILES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(ProfileManager.INSTANCE.getProfileNames(), builder);

    public ProfileCommand() {
        super("perfil", "sputnik.commands.profile.desc", "profile", "perfiles", "profiles");
    }

    @Override
    public void build(LiteralArgumentBuilder<SharedSuggestionProvider> builder) {
        builder
                .executes(ctx -> {
                    list();
                    return SUCCESS;
                })
                .then(literal("list").executes(ctx -> {
                    list();
                    return SUCCESS;
                }))
                .then(literal("save")
                        .then(argument("nombre", StringArgumentType.word()).executes(ctx -> {
                            String name = ctx.getArgument("nombre", String.class);

                            if (!ProfileManager.isValidName(name)) {
                                ChatUtil.error(Component.translatable("sputnik.commands.profile.invalidname", name));
                                return SUCCESS;
                            }

                            if (ProfileManager.INSTANCE.save(name)) {
                                ConfigManager.INSTANCE.save();
                                ChatUtil.info(Component.translatable("sputnik.commands.profile.saved",
                                        ChatFormatting.AQUA + name));
                            } else {
                                ChatUtil.error(Component.translatable("sputnik.commands.profile.savefailed", name));
                            }
                            return SUCCESS;
                        })))
                .then(literal("load")
                        .then(argument("nombre", StringArgumentType.word()).suggests(PROFILES).executes(ctx -> {
                            String name = ctx.getArgument("nombre", String.class);

                            if (ProfileManager.INSTANCE.load(name))
                                ChatUtil.info(Component.translatable("sputnik.commands.profile.loaded",
                                        ChatFormatting.AQUA + name));
                            else
                                ChatUtil.error(Component.translatable("sputnik.commands.profile.notfound", name));
                            return SUCCESS;
                        })))
                .then(literal("delete")
                        .then(argument("nombre", StringArgumentType.word()).suggests(PROFILES).executes(ctx -> {
                            String name = ctx.getArgument("nombre", String.class);

                            if (ProfileManager.INSTANCE.delete(name))
                                ChatUtil.info(Component.translatable("sputnik.commands.profile.deleted",
                                        ChatFormatting.AQUA + name));
                            else
                                ChatUtil.error(Component.translatable("sputnik.commands.profile.notfound", name));
                            return SUCCESS;
                        })));
    }

    private static void list() {
        List<String> profiles = ProfileManager.INSTANCE.getProfileNames();

        if (profiles.isEmpty()) {
            ChatUtil.info(Component.translatable("sputnik.commands.profile.none"));
            return;
        }

        String current = ProfileManager.INSTANCE.getCurrent();
        ChatUtil.info(Component.translatable("sputnik.commands.profile.list", profiles.size()));
        for (String profile : profiles)
            ChatUtil.addMessage((profile.equals(current) ? ChatFormatting.GREEN : ChatFormatting.GRAY) + " - " + profile);
    }
}
