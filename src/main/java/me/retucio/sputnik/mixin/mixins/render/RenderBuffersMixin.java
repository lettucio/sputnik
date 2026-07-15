package me.retucio.sputnik.mixin.mixins.render;

import me.retucio.sputnik.util.render.SputnikBuffers;
import net.minecraft.client.renderer.RenderBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderBuffers.class)
public abstract class RenderBuffersMixin {

    // devolvemos nuestros buffers al pool cuando el juego hace lo propio
    @Inject(method = "endFrame", at = @At("TAIL"))
    private void endSputnikFrame(CallbackInfo ci) {
        SputnikBuffers.endFrame();
    }
}
