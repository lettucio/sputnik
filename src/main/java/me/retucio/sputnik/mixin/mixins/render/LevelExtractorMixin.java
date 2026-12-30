package me.retucio.sputnik.mixin.mixins.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import me.retucio.sputnik.util.CameraUtil;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/** continúa en:
 * @see ScreenEffectRendererMixin
 */
@Mixin(LevelExtractor.class)
public abstract class LevelExtractorMixin {

    // el frustum puede acabar dentro de un bloque con la cámara libre / perspectiva plus (clip)
    @WrapMethod(method = "getViewBlockingState")
    private static @Nullable BlockState noBlockOverlayClippingCamera(LocalPlayer player, Frustum frustum, Operation<@Nullable BlockState> original) {
        if (CameraUtil.isClippingCamera()) return null;
        return original.call(player, frustum);
    }
}
