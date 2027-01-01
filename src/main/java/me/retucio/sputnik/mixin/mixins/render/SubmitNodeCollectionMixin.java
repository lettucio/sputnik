package me.retucio.sputnik.mixin.mixins.render;

import com.mojang.blaze3d.vertex.PoseStack;
import me.retucio.sputnik.util.HandViewScale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// prioridad mayor que fabric-renderer-api-v1 para inyectar también en su submitItem sobrescrito
@Mixin(value = SubmitNodeCollection.class, priority = 1100)
public abstract class SubmitNodeCollectionMixin {

    @Inject(method = "submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V", at = @At("HEAD"))
    private void pushModelScale(Model<?> model, Object state, PoseStack poseStack, RenderType renderType,
                                int lightCoords, int overlayCoords, int tintedColor, UvMapping uvMapping,
                                int outlineColor, CallbackInfo ci) {
        HandViewScale.push(poseStack);
    }

    @Inject(method = "submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V", at = @At("TAIL"))
    private void popModelScale(Model<?> model, Object state, PoseStack poseStack, RenderType renderType,
                               int lightCoords, int overlayCoords, int tintedColor, UvMapping uvMapping,
                               int outlineColor, CallbackInfo ci) {
        HandViewScale.pop(poseStack);
    }

    @Inject(method = "submitItem(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;III[ILnet/minecraft/client/resources/model/geometry/ItemQuads;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V", at = @At("HEAD"))
    private void pushItemScale(PoseStack poseStack, ItemDisplayContext displayContext, int lightCoords,
                               int overlayCoords, int outlineColor, int[] tintLayers, ItemQuads quads,
                               ItemStackRenderState.FoilType foilType, CallbackInfo ci) {
        HandViewScale.push(poseStack);
    }

    @Inject(method = "submitItem(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;III[ILnet/minecraft/client/resources/model/geometry/ItemQuads;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V", at = @At("TAIL"))
    private void popItemScale(PoseStack poseStack, ItemDisplayContext displayContext, int lightCoords,
                              int overlayCoords, int outlineColor, int[] tintLayers, ItemQuads quads,
                              ItemStackRenderState.FoilType foilType, CallbackInfo ci) {
        HandViewScale.pop(poseStack);
    }

    @Inject(method = "submitCustomGeometry(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;)V", at = @At("HEAD"))
    private void pushGeometryScale(PoseStack poseStack, RenderType renderType,
                                   SubmitNodeCollector.CustomGeometryRenderer renderer, CallbackInfo ci) {
        HandViewScale.push(poseStack);
    }

    @Inject(method = "submitCustomGeometry(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;)V", at = @At("TAIL"))
    private void popGeometryScale(PoseStack poseStack, RenderType renderType,
                                  SubmitNodeCollector.CustomGeometryRenderer renderer, CallbackInfo ci) {
        HandViewScale.pop(poseStack);
    }

    @Inject(method = "submitText(Lcom/mojang/blaze3d/vertex/PoseStack;FFLnet/minecraft/util/FormattedCharSequence;ZLnet/minecraft/client/gui/Font$DisplayMode;IIII)V", at = @At("HEAD"))
    private void pushTextScale(PoseStack poseStack, float x, float y, FormattedCharSequence string,
                               boolean dropShadow, Font.DisplayMode displayMode, int lightCoords,
                               int color, int backgroundColor, int outlineColor, CallbackInfo ci) {
        HandViewScale.push(poseStack);
    }

    @Inject(method = "submitText(Lcom/mojang/blaze3d/vertex/PoseStack;FFLnet/minecraft/util/FormattedCharSequence;ZLnet/minecraft/client/gui/Font$DisplayMode;IIII)V", at = @At("TAIL"))
    private void popTextScale(PoseStack poseStack, float x, float y, FormattedCharSequence string,
                              boolean dropShadow, Font.DisplayMode displayMode, int lightCoords,
                              int color, int backgroundColor, int outlineColor, CallbackInfo ci) {
        HandViewScale.pop(poseStack);
    }
}
