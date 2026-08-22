package me.retucio.sputnik.module.modules.player;

import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.settings.NumberSetting;
import me.retucio.sputnik.util.InventoryUtil;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.List;


public class AutoEat extends Module {

    private final NumberSetting hunger = sgGeneral.add(new NumberSetting(
            "hambre", "cuánta hambre es necesaria para comer (puntos de comida)",
            6, 0, 19, 1
    ));

    private boolean eating;

    public AutoEat() {
        super("puto gordo", "come automáticamente al tener hambre", Category.PLAYER);
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;

        if (eating) {
            if (mc.player.getUseItemRemainingTicks() > 0) {
                return;
            } else {
                stopEating();
            }
        }

        if (mc.player.getFoodData().getFoodLevel() <= hunger.getIntValue()) {
            List<ItemStack> sorted = InventoryUtil.findAllStacks(
                    stack -> stack.getItem().components().get(DataComponents.FOOD) != null
            );
            sorted.sort(Comparator.comparingInt(stack -> stack.getItem().components().get(DataComponents.FOOD).nutrition()));
            if (sorted.isEmpty()) return;

            boolean inHotbar = false;
            for (ItemStack stack : sorted) {
                int slot = InventoryUtil.findSlot(s -> stack == s);
                if (Inventory.isHotbarSlot(slot)) {
                    mc.player.getInventory().setSelectedSlot(slot);
                    inHotbar = true;
                }
            }

            if (!inHotbar) {
                int free = mc.player.getInventory().getFreeSlot();

                InventoryUtil.move(InventoryUtil.findSlot(stack -> stack == sorted.getFirst()), free != -1
                        ? free
                        : mc.player.getInventory().getSelectedSlot());

                if (free != -1) {
                    mc.player.getInventory().setSelectedSlot(free);
                }
            }

            startEating();
        }
    }

    private void startEating() {
        eating = true;
        mc.options.keyUse.setDown(true);
    }

    private void stopEating() {
        eating = false;
        mc.options.keyUse.setDown(false);
    }
}
