package me.retucio.sputnik.module.modules.world;

import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.util.EntityUtil;
import me.retucio.sputnik.util.RotationUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enderman;

import java.util.ArrayList;
import java.util.List;


public class Racist extends Module {

    private int lookTimer;
    private final List<Enderman> lookedEndermen = new ArrayList<>();

    public Racist() {
        super("racismo",
                "amego segarro",
                Category.WORLD);
    }

    @Override
    public void onDisable() {
        lookedEndermen.clear();
        super.onDisable();
    }

    @Override
    public void onTick() {
        if (mc.level == null || mc.player == null) return;

        for (Entity entity : mc.level.getEntities().getAll()) {
            if (!(entity instanceof Enderman enderman)) continue;

            if (shouldLookAt(enderman)) {
                lookAtEnderman(enderman);

                lookedEndermen.add(enderman);
                lookTimer = 0;
                return;
            }
        }

        lookTimer++;
    }

    private boolean shouldLookAt(Enderman enderman) {
        return !(lookedEndermen.contains(enderman)) && lookTimer >= 10
                && EntityUtil.hasLineOfSight(mc.player, enderman);
    }

    private void lookAtEnderman(Enderman enderman) {
        RotationUtil.lookAt(RotationUtil.LOW, enderman, EntityUtil.Target.HEAD, 0, RotationUtil.Mode.CLIENT);
    }
}
