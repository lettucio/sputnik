package me.retucio.sputnik.module.modules.world;

import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.event.interact.OpenScreenEvent;
import me.retucio.sputnik.event.network.PacketEvent;
import me.retucio.sputnik.mixin.accessors.AbstractSignEditScreenAccessor;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.util.ChatUtil;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import me.retucio.sputnik.util.NetworkUtil;

import java.util.List;


public class AutoSign extends Module {

    private String[] text = null;

    public AutoSign() {
        super("autocartel",
                "te permite colocar carteles con el mismo texto sin tener que escribirlo uno por uno",
                Category.WORLD);
    }

    @Override
    public void onEnable() {
        if (text == null) ChatUtil.info(Component.translatable("sputnik.module.autosign.placefirst"));
        super.onEnable();
    }

    @Override
    public void onDisable() {
        text = null;
        super.onDisable();
    }

    @EventListener
    private void onOpenScreen(OpenScreenEvent event) {
        if (event.getScreen() instanceof AbstractSignEditScreen screen && text != null && mc != null && mc.player != null) {
            event.cancel();
            SignBlockEntity sign = ((AbstractSignEditScreenAccessor) screen).getBlockEntity();
            fillText(sign.getBlockPos(), sign.getSlotPlayerIsFacing(mc.player), text);
        }
    }

    @EventListener
    private void onSendPacket(PacketEvent.Send event) {
        if (event.getPacket() instanceof ServerboundSignUpdatePacket packet) {
            if (text == null) {
                text = packet.lines().toArray(String[]::new);
            } else {
                event.cancel();
                NetworkUtil.sendPacketNoEvent(new ServerboundSignUpdatePacket(
                        packet.pos(), List.of(text), packet.slot()));
            }
        }
    }

    private void fillText(BlockPos blockPos, SignTextSlot slot, String[] text) {
        mc.getConnection().send(new ServerboundSignUpdatePacket(blockPos, List.of(text), slot));
    }
}
