package me.retucio.sputnik.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.chat.Component;

import java.util.List;

public abstract class Command {

    // utilizar los "registries" ya existentes de Brigadier para el autocompletado
    protected static final CommandBuildContext REGISTRY_ACCESS = Commands.createValidationContext(VanillaRegistries.createWorldLookup());
    protected static final int SUCCESS = com.mojang.brigadier.Command.SINGLE_SUCCESS;

    protected static final Minecraft mc = Minecraft.getInstance();

    private final String name, descriptionKey;
    private final List<String> aliases;

    // la descripción se guarda como clave de traducción, no como texto ya resuelto: los comandos
    // se construyen antes de que se cargue el idioma, así que hay que traducirla al mostrarla
    public Command(String name, String descriptionKey, String... aliases) {
        this.name = name;
        this.descriptionKey = descriptionKey;
        this.aliases = List.of(aliases);
    }

    // métodos "helper" para reducir el "boilerplate"
    protected static <T> RequiredArgumentBuilder<SharedSuggestionProvider, T> argument(final String name, final ArgumentType<T> type) {
        return RequiredArgumentBuilder.argument(name, type);
    }

    protected static LiteralArgumentBuilder<SharedSuggestionProvider> literal(final String name) {
        return LiteralArgumentBuilder.literal(name);
    }

    // para registrar comandos
    public final void registerTo(CommandDispatcher<SharedSuggestionProvider> dispatcher) {
        register(dispatcher, name);
        for (String alias : aliases) register(dispatcher, alias);
    }

    public void register(CommandDispatcher<SharedSuggestionProvider> dispatcher, String name) {
        LiteralArgumentBuilder<SharedSuggestionProvider> builder = LiteralArgumentBuilder.literal(name);
        build(builder);
        dispatcher.register(builder);
    }

    public abstract void build(LiteralArgumentBuilder<SharedSuggestionProvider> builder);

    public String getName() {
        return name;
    }

    public String getDescriptionKey() {
        return descriptionKey;
    }

    public Component getDescription() {
        return Component.translatable(descriptionKey);
    }

    public List<String> getAliases() {
        return aliases;
    }

    public String toString() {
        return me.retucio.sputnik.command.CommandManager.INSTANCE.getPrefix() + name;
    }

    public String toString(String... args) {
        StringBuilder sb = new StringBuilder(toString());
        for (String arg : args) sb.append(" ").append(arg);
        return sb.toString();
    }
}
