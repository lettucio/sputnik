package me.retucio.sputnik.module.modules.movement;

import com.github.retucio.neutrino.EventListener;
import me.retucio.sputnik.event.interact.UpdateInventoryEvent;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.settings.NumberSetting;
import me.retucio.sputnik.util.InventoryUtil;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;


public class ItemMagnet extends Module {

    private final NumberSetting range = sgGeneral.add(new NumberSetting(
            "rango", "rango de recogida de items",
            6, 1, 32, 0.5f
    ));

    @Nullable
    private ItemEntity current = null;

    private AABB box = null;

    private final List<ItemEntity> cannotPickUp = new ArrayList<>();

    private int cooldown = 0;

    public ItemMagnet() {
        super("imán de items", "recoge items distantes rápidamente mediante paquetes de movimiento", Category.MOVEMENT);
    }

    @Override
    public void onEnable() {
        current = null;
        cooldown = 0;
    }

    @Override
    public void onDisable() {
        current = null;
        cooldown = 0;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null || mc.getConnection() == null) return;

        if (current != null && !current.isAlive()) {
            current = null;
            cooldown = 0;
        }

        if (current != null) {
            box = mc.player.getVehicle() == null
                    ? mc.player.getBoundingBox()
                    : mc.player.getVehicle().getBoundingBox().minmax(mc.player.getBoundingBox()).inflate(1.0, 0, 1.0);

            if (!box.intersects(current.getBoundingBox())) {
                if (cooldown > 0) {
                    cooldown--;
                    return;
                }

                Vec3 realPos = mc.player.position();

                // tparse al item
                mc.getConnection().send(new ServerboundMovePlayerPacket.Pos(
                        current.getX(), current.getY(), current.getZ(),
                        mc.player.onGround(),
                        mc.player.horizontalCollision
                ));

                // para evitar desync
                mc.getConnection().send(new ServerboundMovePlayerPacket.Pos(
                        realPos.x, realPos.y, realPos.z,
                        mc.player.onGround(),
                        mc.player.horizontalCollision
                ));

                // pequeño margen antes de reintentar con el mismo ítem
                cooldown = 2;
            }
            return;
        }

        for (Entity entity : mc.level.getEntities().getAll()) {
            if (entity.is(mc.player)) continue;
            if (entity.distanceToSqr(mc.player) > range.getFloatValue() * range.getFloatValue()) continue;

            if (entity instanceof ItemEntity item) {
                if (cannotPickUp.contains(item)) continue;

                if (InventoryUtil.findSlot(stack -> stack.is(item.getItem().getItem()) && stack.getCount() < stack.getMaxStackSize()) == -1
                        && mc.player.getInventory().getFreeSlot() == -1
                ) {
                    cannotPickUp.add(item);
                    continue;
                }

                current = item;
                cooldown = 0;
                return;
            }
        }
    }

    @EventListener
    private void onInventoryChange(UpdateInventoryEvent event) {
        cannotPickUp.clear();
    }

}