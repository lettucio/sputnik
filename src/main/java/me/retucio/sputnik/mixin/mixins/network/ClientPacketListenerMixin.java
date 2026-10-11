package me.retucio.sputnik.mixin.mixins.network;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import me.retucio.sputnik.command.CommandManager;
import me.retucio.sputnik.event.network.SendMessageEvent;
import me.retucio.sputnik.util.ChatUtil;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static me.retucio.sputnik.Sputnik.*;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {

    @Unique
    private boolean ignoreChatMessage;

    @Shadow
    public abstract void sendChat(String content);

    @Inject(method = "sendChat", at = @At("HEAD"), cancellable = true)
    private void onSendMessage(String content, CallbackInfo ci) {
        if (ignoreChatMessage) return;
        if (!content.startsWith(CommandManager.INSTANCE.getPrefix())) {
            SendMessageEvent event = EVENT_BUS.post(new SendMessageEvent(content));
            if (!event.isCancelled()) {
                ignoreChatMessage = true;
                sendChat(event.getMessage());
                ignoreChatMessage = false;
            }
            ci.cancel();
            return;
        };

        try {
            CommandManager.dispatch(content.substring(CommandManager.INSTANCE.getPrefix().length()));
        } catch (CommandSyntaxException e) {
            ChatUtil.error(e.getMessage());
        }

        mc.gui.hud.getChat().addRecentChat(content);
        ci.cancel();
    }
}
