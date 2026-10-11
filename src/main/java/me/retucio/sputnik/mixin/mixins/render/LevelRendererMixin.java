package me.retucio.sputnik.mixin.mixins.render;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.event.render.Render3DEvent;
import me.retucio.sputnik.event.render.RenderBlockOutlineEvent;
import me.retucio.sputnik.module.ModuleManager;
import me.retucio.sputnik.module.modules.camera.Freecam;
import me.retucio.sputnik.module.modules.render.BreakingProgress;
import me.retucio.sputnik.util.render.SputnikBuffers;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.util.profiling.Profiler;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import static me.retucio.sputnik.Sputnik.EVENT_BUS;
import static me.retucio.sputnik.Sputnik.mc;


@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Unique
    private BreakingProgress bp;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void getModules(EntityRenderDispatcher entityRenderDispatcher, BlockEntityRenderDispatcher blockEntityRenderDispatcher, ModelManager modelManager, TextureManager textureManager, AtlasManager atlasManager, ShaderManager shaderManager, GameRenderer gameRenderer, int width, int height, CallbackInfo ci) {
        bp = ModuleManager.INSTANCE.getModuleByClass(BreakingProgress.class);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void render(GraphicsResourceAllocator resourceAllocator, boolean renderOutline,
                        CameraRenderState cameraState, GpuBufferSlice terrainFog, Vector4f fogColor,
                        boolean shouldRenderSky, boolean shouldRenderWeather, CallbackInfo ci) {
        if (mc == null || mc.level == null) return;
        ProfilerFiller profiler = Profiler.get();

        PoseStack matrices = new PoseStack();
        matrices.pushPose();

        matrices.rotate(Axis.XP.rotationDegrees(cameraState.xRot));
        matrices.rotate(Axis.YP.rotationDegrees(cameraState.yRot + 180f));

        profiler.push(Sputnik.MOD_ID + "-3d");
        EVENT_BUS.post(new Render3DEvent(matrices, mc.getDeltaTracker(), cameraState));
        SputnikBuffers.flush();  // antes de que empiece el hud

        profiler.pop();
        matrices.popPose();
    }

    @Inject(method = "submitBlockOutline", at = @At("HEAD"), cancellable = true)
    private void noRenderBlockOutlinesFreecam(PoseStack poseStack, SubmitNodeCollector collector, LevelRenderState levelRenderState, CallbackInfo ci) {
        Freecam freecam = ModuleManager.INSTANCE.getModuleByClass(Freecam.class);
        if (freecam.isEnabled() && !freecam.blockOutlines.getValue()) ci.cancel();
    }

    // puto mojang con sus nombres confusos
    @ModifyArgs(method = "submitBlockOutline", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;submitHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/state/level/BlockOutlineRenderState;IFZ)V"))
    private void modifyBlockOutline(Args args) {
        // ahora cuatro cinco... (rip 67)
        RenderBlockOutlineEvent event = EVENT_BUS.post(new RenderBlockOutlineEvent(args.get(4), args.get(5)));
        if (event.getColor() != (int) args.get(4))
            args.set(4, event.getColor());
        if (event.getLineWidth() != (float) args.get(5))
            args.set(5, event.getLineWidth());
    }

    @Inject(method = "submitBlockDestroyAnimation", at = @At("HEAD"), cancellable = true)
    private void cancelBreakingAnim(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, LevelRenderState levelRenderState, CallbackInfo ci) {
        if (!bp.isEnabled()) return;
        if (bp.cancelAnim.getValue()) {
            ci.cancel();
        }
    }
}
