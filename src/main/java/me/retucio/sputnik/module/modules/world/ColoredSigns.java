package me.retucio.sputnik.module.modules.world;

import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.event.network.PacketEvent;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.settings.StringSetting;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import me.retucio.sputnik.util.NetworkUtil;

import java.util.ArrayList;


public class ColoredSigns extends Module {

    private final StringSetting symbol = sgGeneral.add(new StringSetting(
            "símbolo",
            "símbolo a reemplazar por \"§\"",
            "&",
            5
    ));

    public ColoredSigns() {
        super("carteles gays",
                "te permite usar un símbolo a elegir como § para añadir formato a estos.",
                Category.WORLD);
    }

    @EventListener
    private void onSendPacket(PacketEvent.Send event) {
        if (event.getPacket() instanceof ServerboundSignUpdatePacket packet) {
            event.cancel();
            NetworkUtil.sendPacketNoEvent(new ServerboundSignUpdatePacket(
                    packet.pos(), packet.lines().stream()
                    .map(line -> line.replace(symbol.getValue(), "\247" + "\247a"))
                    .toList(), packet.slot()));
        }
    }
}
