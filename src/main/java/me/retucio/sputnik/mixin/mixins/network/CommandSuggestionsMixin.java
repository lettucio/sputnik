package me.retucio.sputnik.mixin.mixins.network;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.Suggestions;
import me.retucio.sputnik.command.CommandManager;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.suggestions.SuggestionContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.CompletableFuture;

import static me.retucio.sputnik.Sputnik.mc;

@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsMixin {

    @Shadow
    private SuggestionBox.Result currentParse;

    @Shadow
    private boolean currentParseIsCommand;

    @Shadow
    private boolean currentParseIsMessage;

    @Shadow @Final
    private EditBox input;

    @Shadow
    private CommandSuggestions.SuggestionsList suggestions;

    @Shadow
    private boolean keepSuggestions;

    @Shadow
    private CompletableFuture<Suggestions> pendingSuggestions;

    @Shadow
    protected abstract void updateUsageInfo(ParseResults<? extends SuggestionContext> currentParse, Suggestions suggestions);

    @Inject(
            method = "updateCommandInfo",
            at = @At(value = "INVOKE", target = "Lcom/mojang/brigadier/StringReader;canRead()Z", remap = false),
            cancellable = true
    )
    private void onRefresh(CallbackInfo ci, @Local(name = "reader") StringReader reader) {
        String prefix = CommandManager.INSTANCE.getPrefix();
        int length = prefix.length();

        if (reader.canRead(length) && reader.getString().startsWith(prefix, reader.getCursor())) {
            reader.setCursor(reader.getCursor() + length);

            if (currentParse == null) {
                SuggestionBox suggestionBox = mc.getConnection().commandSuggestions();
                currentParse = suggestionBox.parse(reader, mc.getConnection().getSuggestionsProvider());
                currentParseIsCommand = true;
                currentParseIsMessage = currentParse.hasMessageArguments();
            }

            int cursor = input.getCursorPosition();
            if (cursor >= length && (suggestions == null || !keepSuggestions)) {
                pendingSuggestions = currentParse.computeSuggestions(cursor);
                pendingSuggestions.thenAccept(suggestionResult -> {
                    if (pendingSuggestions.isDone()) {
                        updateUsageInfo(currentParse.parseResults(), suggestionResult);
                    }
                });
            }
            ci.cancel();
        }
    }
}
