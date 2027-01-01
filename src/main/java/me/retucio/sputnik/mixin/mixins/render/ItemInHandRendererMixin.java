package me.retucio.sputnik.mixin.mixins.render;

import com.mojang.blaze3d.vertex.PoseStack;
import me.retucio.sputnik.event.render.RenderHeldItemEvent;
import me.retucio.sputnik.module.ModuleManager;
import me.retucio.sputnik.module.modules.render.HandView;
import me.retucio.sputnik.util.HandViewScale;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static me.retucio.sputnik.Sputnik.*;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class ItemInHandRendererMixin {

    @Unique
    HandView handView;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void getModules(CallbackInfo ci) {
        handView = ModuleManager.INSTANCE.getModuleByClass(HandView.class);
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void applyHandView(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state,
                               float frameInterp, float xRot, InteractionHand hand, float attack,
                               ItemStack itemStack, float inverseArmHeight, PoseStack matrices,
                               SubmitNodeCollector submitNodeCollector, int lightCoords, CallbackInfo ci) {
        if (!handView.isEnabled()) {
            if (!itemStack.isEmpty()) EVENT_BUS.post(new RenderHeldItemEvent(matrices, hand));
            return;
        }
        if (itemStack.isEmpty()) {
            handView.transformArm(matrices);
            setScale(handView.getArmScale());
        } else {
            handView.transformHeldItem(matrices, hand);
            setScale(handView.getHeldItemScale(hand));
            EVENT_BUS.post(new RenderHeldItemEvent(matrices, hand));
        }
    }

    @Unique
    private void setScale(Vec3 scale) {
        HandViewScale.set((float) scale.x, (float) scale.y, (float) scale.z);
    }

    @Inject(method = "submitArmWithItem", at = @At("TAIL"))
    private void clearHandViewScale(CallbackInfo ci) {
        HandViewScale.clear();
    }

    @Inject(method = "applyEatTransform", at = @At(value = "INVOKE", target = "Ljava/lang/Math;pow(DD)D", shift = At.Shift.BEFORE), cancellable = true)
    private void cancelTransformations(PoseStack matrices, float frameInterp, HumanoidArm arm,
                                       float remainingUseTicks, int useDuration, CallbackInfo ci) {
        if (handView.isEnabled() && handView.noFood.getValue()) ci.cancel();
    }

    @ModifyArg(method = "submitHandsWithItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;submitArmWithItem(Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"), index = 7)
    private float removeEquipOffset(float offset) {
        return handView.isEnabled() && (handView.skipSwapping.getValue() || handView.oldAnimations.getValue())
                ? 0 : offset;
    }
}
