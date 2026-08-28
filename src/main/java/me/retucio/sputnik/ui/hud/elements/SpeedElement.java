package me.retucio.sputnik.ui.hud.elements;

import me.retucio.sputnik.module.modules.client.Hud;
import me.retucio.sputnik.ui.hud.TextHudElement;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;


public class SpeedElement extends TextHudElement {

    public SpeedElement() {
        super("velocidad", 0, (mc.getWindow().getGuiScaledHeight() - mc.font.lineHeight) / 2);
    }

    @Override
    public String getText(float delta, Hud hud) {
        if (mc.player == null) return getPreviewText();

        String unit = hud.speedUnit.getValue().getSymbol();

        // solo velocidad horizontal
        float speed = Mth.sqrt(
                (float) (mc.player.getDeltaMovement().x() * mc.player.getDeltaMovement().x())
                + (float) (mc.player.getDeltaMovement().z() * mc.player.getDeltaMovement().z())
        );
        if (hud.speedUnit.is(Hud.SpeedUnits.BPS)) {
            speed = speed * 20;
        } else if (hud.speedUnit.is(Hud.SpeedUnits.KBPH)) {
            speed = speed * 20 * 3600 / 1000;
        }

        return String.format("%.2f %s", speed, unit);
    }

    @Override
    public String getPreviewText() {
        return "0 b/s";
    }

    @Override
    public List<Component> getTooltip() {
        return List.of(
                Component.translatable("sputnik.hud.elementos.velocidad.name"),
                Component.translatable("sputnik.hud.elementos.velocidad.desc")
        );
    }
}
