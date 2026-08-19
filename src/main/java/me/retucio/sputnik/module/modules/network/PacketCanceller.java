package me.retucio.sputnik.module.modules.network;

import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.event.network.PacketEvent;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.settings.ListSetting;
import me.retucio.sputnik.util.Lists;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketType;
import org.jspecify.annotations.NonNull;


public class PacketCanceller extends Module {

    private final ListSetting<PacketType<? extends @NonNull Packet<?>>> c2s = sgGeneral.add(new ListSetting(
        "cliente > servidor", "paquetes a cancelar, dirección servidor",
            Lists.c2sPacketList, Lists.allFalse(Lists.c2sPacketList), Lists.c2sPacketNames
    ));

    private final ListSetting<PacketType<? extends @NonNull Packet<?>>> s2c = sgGeneral.add(new ListSetting(
            "servidor > cliente", "paquetes a cancelar, dirección cliente",
            Lists.s2cPacketList, Lists.allFalse(Lists.s2cPacketList), Lists.s2cPacketNames
    ));

    public PacketCanceller() {
        super("cancelador de paquetes", "cancela los paquetes seleccionados", Category.NETWORK);
    }


    @EventListener
    private void onPacketSend(PacketEvent.Send event) {
        if (c2s.isEnabled(event.getPacket().type())) {
            event.cancel();
        }
    }

    @EventListener
    private void onPacketReceive(PacketEvent.Receive event) {
        if (s2c.isEnabled(event.getPacket().type())) {
            event.cancel();
        }
    }
}
