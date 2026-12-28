package me.retucio.sputnik.mixin.accessors;

import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {

    // 26.4 devuelve SlotWidget en vez de Slot
    @Invoker("getHoveredSlot")
    @Nullable SlotWidget callGetHoveredSlot();

    @Accessor("doubleclick")
    void setDoubleClicking(boolean doubleClicking);
}
