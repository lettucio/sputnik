package me.retucio.sputnik.mixinterfaces;

import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;


public interface IEntityRenderState {

    @Nullable
    Entity sputnik$getEntity();

    void sputnik$setEntity(Entity entity);
}