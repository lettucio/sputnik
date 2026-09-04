package me.retucio.sputnik.mixin.mixins.misc;

import me.retucio.sputnik.util.Lists;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Holder.Reference.class)
public abstract class ReferenceMixin<T> {

    @Shadow
    private @Nullable DataComponentMap components;

    @Shadow
    private @Nullable T value;

    @Inject(method = "bindComponents", at = @At("TAIL"))
    private void onBindComponents(DataComponentMap components, CallbackInfo ci) {
        if (this.components == null || !this.components.has(DataComponents.FOOD)) return;
        if (!(this.value instanceof Item item)) return;

        Lists.foodList.add(item);
        Lists.foodNames.put(item, BuiltInRegistries.ITEM.getKey(item).toLanguageKey());
    }
}