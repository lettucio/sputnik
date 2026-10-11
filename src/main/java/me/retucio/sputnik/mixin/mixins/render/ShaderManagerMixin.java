package me.retucio.sputnik.mixin.mixins.render;

import me.retucio.sputnik.util.render.Pipelines;
import me.retucio.sputnik.util.render.PostShaders;
import net.minecraft.client.renderer.ShaderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.packs.resources.PreparableReloadListener;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Mixin(ShaderManager.class)
public abstract class ShaderManagerMixin {

    @Inject(method = "reload", at = @At("RETURN"))
    private void onReload(PreparableReloadListener.SharedState state, Executor preparationExecutor,
                          PreparableReloadListener.PreparationBarrier barrier, Executor applyExecutor,
                          CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        cir.getReturnValue().thenRun(() -> {
            Pipelines.init();
            PostShaders.reload();
        });
    }
}
