package me.retucio.sputnik.mixin.mixins.render;

import me.retucio.sputnik.mixinterfaces.IEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;


@Mixin(EntityRenderState.class)
public abstract class EntityRenderStateMixin implements IEntityRenderState {
    @Unique
    private Entity entity;

    @Override
    @Nullable
    public Entity sputnik$getEntity() {
        return entity;
    }

    @Override
    public void sputnik$setEntity(Entity entity) {
        this.entity = entity;
    }
}