package me.retucio.sputnik.mixin.mixins.player;

import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.event.interact.UpdateInventoryEvent;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(Inventory.class)
public abstract class InventoryMixin {

    @Shadow @Final
    private NonNullList<ItemStack> items;

    @Inject(method = "setChanged", at = @At("HEAD"))
    private void onChange(CallbackInfo ci) {
        Sputnik.EVENT_BUS.post(new UpdateInventoryEvent(items));
    }
}
