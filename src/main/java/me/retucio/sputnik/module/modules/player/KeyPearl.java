package me.retucio.sputnik.module.modules.player;

import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.settings.BooleanSetting;
import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.InventoryUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;


public class KeyPearl extends Module {

    private final BooleanSetting swapBack = sgGeneral.add(new BooleanSetting(
            "cambiar de vuelta",
            "cambiar el ítem de vuelta a su lugar o seleccionar el slot original",
            true
    ));

    public KeyPearl() {
        super("tecla de perla", "lanza una perla con una tecla", Category.PLAYER);
        keyMode.setValue(KeyMode.HOLD);
    }

    private int prevSlot = -1;
    private int prevStackSlot = -1;
    private int heldSlot = -1;
    private boolean didMoveItem = false;
    private boolean ready = false;

    @Override
    public void onEnable() {
        if (mc.player == null) return;

        if (!switchToPearl()) {
            ChatUtil.error(Component.translatable("sputnik.module.keypearl.nopearls"));
            toggle();
            return;
        }

        ready = true;
        super.onEnable();
    }

    @Override
    // al desactivar para poder prever la trayectoria si trayectorias está activado
    public void onDisable() {
        if (ready && mc.player != null) {
            throwPearl();
            switchBack();
        }

        prevSlot = -1;
        prevStackSlot = -1;
        heldSlot = -1;
        didMoveItem = false;
        ready = false;
        super.onDisable();
    }

    private boolean switchToPearl() {
        Inventory inv = mc.player.getInventory();

        int slot = InventoryUtil.findSlot(stack -> stack.is(Items.ENDER_PEARL));
        if (slot < 0) return false;

        if (Inventory.isHotbarSlot(slot)) {
            prevSlot = inv.getSelectedSlot();
            inv.setSelectedSlot(slot);
            return true;
        }

        // la mano secundaria es el 40 en el inventario, pero el 45 en el menú
        prevStackSlot = slot == Inventory.SLOT_OFFHAND ? 45 : slot;
        heldSlot = inv.getSelectedSlot();
        InventoryUtil.swapWithHotbar(prevStackSlot, heldSlot);
        didMoveItem = true;
        return true;
    }

    private void throwPearl() {
        if (!mc.player.getMainHandItem().is(Items.ENDER_PEARL)) return;
        mc.startUseItem();
    }

    private void switchBack() {
        if (!swapBack.getValue()) return;
        if (didMoveItem) {
            InventoryUtil.swapWithHotbar(prevStackSlot, heldSlot);
        } else if (prevSlot >= 0) {
            mc.player.getInventory().setSelectedSlot(prevSlot);
        }
    }
}