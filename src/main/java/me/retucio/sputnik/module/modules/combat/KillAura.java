package me.retucio.sputnik.module.modules.combat;

import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.SettingGroup;
import me.retucio.sputnik.module.setting.settings.BooleanSetting;
import me.retucio.sputnik.module.setting.settings.EnumSetting;
import me.retucio.sputnik.module.setting.settings.ListSetting;
import me.retucio.sputnik.module.setting.settings.NumberSetting;
import me.retucio.sputnik.util.Lists;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;


public class KillAura extends Module {

    private final SettingGroup sgEntities = addSg(new SettingGroup("entidades", true));

    private final NumberSetting reach = sgGeneral.add(new NumberSetting(
            "alcance", "qué tan lejos extender el brazo",
            3.0f, 0.1f, 64.0f, 0.1f
    ));

    private final EnumSetting<AttackMode> attackMode = sgGeneral.add(new EnumSetting<>(
            "modo de ataque", "elige de qué manera atacar",
            AttackMode.class, AttackMode.TIMED
    ));

    private final NumberSetting cooldownPercentage = sgGeneral.add(new NumberSetting(
            "porcentaje de cooldown", "cuánto esperar a que se llene la barrita de ataque",
            100, 0, 100, 1
    ));

    private final BooleanSetting swingHand = sgGeneral.add(new BooleanSetting(
            "mover la mano", "mover la mano al atacar",
            true
    ));

    private final EnumSetting<ListMode> listMode = sgEntities.add(new EnumSetting<>(
            "modo de lista", "cómo interpretar la lista",
            ListMode.class, ListMode.WHITELIST
    ));

    private final ListSetting<EntityType<? extends Entity>> whitelist = sgEntities.add(new ListSetting<>(
            "entidades", "qué entidades atacar",
            Lists.entityList, Lists.allFalse(Lists.entityList), Lists.entityNames
    )).visibility(() -> listMode.is(ListMode.WHITELIST));

    private final ListSetting<EntityType<? extends Entity>> blacklist = sgEntities.add(new ListSetting<>(
            "entidades ", "qué entidades NO atacar",
            Lists.entityList, Lists.allFalse(Lists.entityList), Lists.entityNames
    )).visibility(() -> listMode.is(ListMode.BLACKLIST));

    public KillAura() {
        super("killaura", "si la violencia no funciona, es porque no has aplicado la suficiente", Category.COMBAT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null) return;

        Entity target = findClosestTarget();
        if (target != null) {
            attack(target);
        }
    }

    private Entity findClosestTarget() {
        Entity closest = null;
        double closestDistSq = reach.getValue() * reach.getValue();

        for (Entity entity : mc.level.getEntities().getAll()) {
            if (!shouldAttack(entity)) continue;

            double distSq = entity.distanceToSqr(mc.player);
            if (distSq > closestDistSq) continue;

            closest = entity;
            closestDistSq = distSq;
        }
        return closest;
    }

    private void attack(Entity entity) {
        if (mc.player.getAttackStrengthScale(0) < cooldownPercentage.getNormalizedValue()
                && attackMode.is(AttackMode.TIMED)
        ) {
            return;
        }

        if (!mc.level.isTickingEntity(entity)) return;

        if (swingHand.getValue()) {
            mc.player.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
        }

        mc.gameMode.attack(mc.player, entity);
    }

    private boolean shouldAttack(Entity entity) {
        if (entity.is(mc.player)) return false;
        if (!entity.isAlive()) return false;
        if (entity.distanceToSqr(mc.player) > reach.getValue() * reach.getValue()) {
            return false;
        }

        return switch (listMode.getValue()) {
            case WHITELIST -> whitelist.isEnabled(entity.getType());
            case BLACKLIST -> !blacklist.isEnabled(entity.getType());
        };
    }

    private enum AttackMode {
        TIMED("timeado"),
        SPAM("spam");

        private final String name;
        AttackMode(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }

    private enum ListMode {
        WHITELIST("lista blanca (incluir)"),
        BLACKLIST("lista negra (excluir)");

        private final String name;
        ListMode(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }

}
