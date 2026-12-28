package me.retucio.sputnik.mixin.accessors;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

@Mixin(RenderSetup.class)
public interface RenderSetupAccessor {

    @Accessor("pipelineProvider")
    Function<@Nullable OitStage, @Nullable RenderPipeline> getPipelineProvider();

    @Accessor("textureTransform")
    TextureTransform getTextureTransform();

    @Accessor("layeringTransform")
    LayeringTransform getLayeringTransform();
}
