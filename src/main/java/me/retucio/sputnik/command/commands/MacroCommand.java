package me.retucio.sputnik.command.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import me.retucio.sputnik.command.Command;
import me.retucio.sputnik.macro.Macro;
import me.retucio.sputnik.macro.MacroManager;
import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.KeyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.List;


public class MacroCommand extends Command {

    private static final SuggestionProvider<SharedSuggestionProvider> MACROS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(
                    MacroManager.INSTANCE.getMacros().stream().map(Macro::getName), builder);

    public MacroCommand() {
        super("macro", "sputnik.commands.macro.desc", "macros");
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
                // por ahora "add" solo crea macros de chat
                .then(literal("add")
                        .then(argument("nombre", StringArgumentType.word()).executes(ctx -> {
                            String name = ctx.getArgument("nombre", String.class);

                            if (MacroManager.INSTANCE.add(new Macro.Chat(name)))
                                ChatUtil.info(Component.translatable("sputnik.commands.macro.added",
                                        ChatFormatting.AQUA + name));
                            else
                                ChatUtil.error(Component.translatable("sputnik.commands.macro.exists", name));
                            return SUCCESS;
                        })))
                .then(literal("remove")
                        .then(argument("nombre", StringArgumentType.word()).suggests(MACROS).executes(ctx -> {
                            Macro macro = get(ctx.getArgument("nombre", String.class));
                            if (macro == null) return SUCCESS;

                            MacroManager.INSTANCE.remove(macro);
                            ChatUtil.info(Component.translatable("sputnik.commands.macro.removed",
                                    ChatFormatting.AQUA + macro.getName()));
                            return SUCCESS;
                        })))
                .then(literal("line")
                        .then(argument("nombre", StringArgumentType.word()).suggests(MACROS)
                                .then(argument("línea", StringArgumentType.greedyString()).executes(ctx -> {
                                    Macro.Chat macro = getChat(ctx.getArgument("nombre", String.class));
                                    if (macro == null) return SUCCESS;

                                    String line = ctx.getArgument("línea", String.class);
                                    macro.getLines().add(line);
                                    MacroManager.INSTANCE.save();

                                    ChatUtil.info(Component.translatable("sputnik.commands.macro.lineadded",
                                            ChatFormatting.AQUA + macro.getName()));
                                    return SUCCESS;
                                }))))
                .then(literal("clear")
                        .then(argument("nombre", StringArgumentType.word()).suggests(MACROS).executes(ctx -> {
                            Macro.Chat macro = getChat(ctx.getArgument("nombre", String.class));
                            if (macro == null) return SUCCESS;

                            macro.getLines().clear();
                            MacroManager.INSTANCE.save();

                            ChatUtil.info(Component.translatable("sputnik.commands.macro.cleared",
                                    ChatFormatting.AQUA + macro.getName()));
                            return SUCCESS;
                        })))
                .then(literal("run")
                        .then(argument("nombre", StringArgumentType.word()).suggests(MACROS).executes(ctx -> {
                            Macro macro = get(ctx.getArgument("nombre", String.class));
                            if (macro != null) macro.run();
                            return SUCCESS;
                        })));
    }

    private static Macro get(String name) {
        Macro macro = MacroManager.INSTANCE.getByName(name);
        if (macro == null) ChatUtil.error(Component.translatable("sputnik.commands.macro.notfound", name));
        return macro;
    }

    // para los subcomandos que solo tienen sentido con líneas de chat (line, clear): si la
    // macro existe pero es de otro tipo, avisa y devuelve null
    private static Macro.Chat getChat(String name) {
        Macro macro = get(name);
        if (macro == null) return null;

        if (!(macro instanceof Macro.Chat chat)) {
            ChatUtil.error(Component.translatable("sputnik.commands.macro.notchat", macro.getName()));
            return null;
        }
        return chat;
    }

    private static void list() {
        List<Macro> macros = MacroManager.INSTANCE.getMacros();

        if (macros.isEmpty()) {
            ChatUtil.info(Component.translatable("sputnik.commands.macro.none"));
            return;
        }

        ChatUtil.info(Component.translatable("sputnik.commands.macro.list", macros.size()));
        for (Macro macro : macros) {
            // líneas en las de chat, teclas en las Keybind
            int count = switch (macro) {
                case Macro.Chat chat -> chat.getLines().size();
                case Macro.Keybind keybind -> keybind.getKeys().size();
                default -> 0;
            };

            ChatUtil.addMessage(ChatFormatting.GRAY + " - " + macro.getName()
                    + ChatFormatting.DARK_GRAY + " [" + KeyUtil.getKeyName(macro.getKey()) + "] "
                    + count);
        }
    }
}