package me.retucio.sputnik.module.modules.player;

import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.settings.BooleanSetting;
import me.retucio.sputnik.module.setting.settings.ListSetting;
import me.retucio.sputnik.module.setting.settings.NumberSetting;
import me.retucio.sputnik.util.InventoryUtil;

import me.retucio.sputnik.util.Lists;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

import java.util.Comparator;
import java.util.List;


public class AutoEat extends Module {

    private final NumberSetting hunger = sgGeneral.add(new NumberSetting(
            "hambre", "cuánta hambre es necesaria para comer (puntos de comida)",
            6, 0, 19, 1
    ));

    private final NumberSetting whenToStop = sgGeneral.add(new NumberSetting(
            "cuándo parar", "cuántos puntos de comida hace falta tener para parar de comer",
            20, 1, 20, 1
    ));

    private final ListSetting<Item> blacklist = sgGeneral.add(new ListSetting<>(
            "lista negra", "alimentos a NO comer",
            () -> Lists.foodList,
            () -> Lists.allFalseExcept(Lists.foodList, this::isBad),
            () -> Lists.foodNames
    ));

    private boolean eating;

    public AutoEat() {
        super("puto gordo", "come aut/omáticamente al tener hambre", Category.PLAYER);
    }

    @Override
    public void onDisable() {
        if (eating) stopEating();
        super.onDisable();
    }

    @Override
    public void onTick() {
        if (mc.player == null) return;

        if (eating) {
            if (mc.player.getUseItemRemainingTicks() > 0) {
                return;
            } else {
                if (mc.player.getFoodData().getFoodLevel() >= whenToStop.getIntValue()) {
                    stopEating();
                }
            }
        }

        if (mc.player.getFoodData().getFoodLevel() <= hunger.getIntValue()) {
            List<ItemStack> sorted = InventoryUtil.findAllStacks(
                    stack -> stack.getItem().components().get(DataComponents.FOOD) != null
            );
            sorted.sort(Comparator.comparingInt(
                    (ItemStack s) -> s.getItem().components().get(DataComponents.FOOD).nutrition()
            ).reversed());

            if (sorted.isEmpty()) return;

            sorted.removeIf(stack -> blacklist.isEnabled(stack.getItem()));

            boolean inHotbar = false;
            for (ItemStack stack : sorted) {
                int slot = InventoryUtil.findSlot(s -> stack == s);
                if (Inventory.isHotbarSlot(slot)) {
                    mc.player.getInventory().setSelectedSlot(slot);
                    inHotbar = true;
                    break;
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

    private boolean isBad(Item item) {
        Consumable consumable = item.components().get(DataComponents.CONSUMABLE);
        if (consumable == null) return false;
        return consumable.onConsumeEffects().stream()
                .anyMatch(effect -> effect instanceof ApplyStatusEffectsConsumeEffect applyEffects
                        && applyEffects.effects().stream().anyMatch(mobEffectInstance ->
                                !mobEffectInstance.getEffect().value().isBeneficial()));
    }
}
