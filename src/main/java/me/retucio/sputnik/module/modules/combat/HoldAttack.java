package me.retucio.sputnik.module.modules.combat;

import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.settings.BooleanSetting;
import me.retucio.sputnik.module.setting.settings.EnumSetting;
import me.retucio.sputnik.module.setting.settings.NumberSetting;
import net.minecraft.world.phys.EntityHitResult;


/**
 * @author retucio
 */

public class HoldAttack extends Module {

    private final EnumSetting<AttackMode> mode = sgGeneral.add(new EnumSetting<>(
            "modo de ataque",
            "cómo atacar",
            AttackMode.class,
            AttackMode.TIME
    ));

    private final NumberSetting timeCooldown = sgGeneral.add(new NumberSetting(
            "cooldown",
            "cómo de llena tiene que estar la barra de ataque antes de atacar",
            84.8f, 0.0f, 100.0f, 0.1f
    )).visibility(() -> mode.is(AttackMode.TIME));

    private final NumberSetting spamCooldown = sgGeneral.add(new NumberSetting(
            "cooldown ",
            "cada cuánto atacar, en ticks",
            0, 0, 40, 1
    )).visibility(() -> mode.is(AttackMode.SPAM));

    private final BooleanSetting attackInScreens = sgGeneral.add(new BooleanSetting(
            "atacar en pantallas",
            "atacar aun estando en una pantalla",
            false
    ));

    private int counter = 0;

    public HoldAttack() {
        super("autoataque", "mantén pulsado el clic para atacar automáticamente", Category.COMBAT);
        mode.onUpdate(v -> counter = 0);
    }

    @Override
    public void onEnable() {
        counter = 0;
        super.onEnable();
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.gameMode == null || mc.getCameraEntity() == null) return;

        counter++;

        if (mc.gui.screen() != null && !attackInScreens.getValue()) {
            return;
        }

        if (!mc.options.keyAttack.isDown()) {
            return;
        }

        if (!(mc.hitResult instanceof EntityHitResult ehr)) {
            return;
        }

        if (mode.is(AttackMode.TIME)) {
            if (mc.player.getAttackStrengthScale(0) < timeCooldown.getNormalizedValue()) {
                return;
            }
        } else if (mode.is(AttackMode.SPAM)) {
            if (counter < spamCooldown.getIntValue()) {
                return;
            }
        }

        mc.gameMode.attack(mc.player, ehr.getEntity());
        counter = 0;
    }

    private enum AttackMode {
        SPAM("spamear"),
        TIME("timear");

        private final String name;
        AttackMode(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }
}
