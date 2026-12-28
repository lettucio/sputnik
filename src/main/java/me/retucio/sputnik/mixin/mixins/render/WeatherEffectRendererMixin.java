package me.retucio.sputnik.mixin.mixins.render;

import net.minecraft.client.renderer.oit.OitStage;
import me.retucio.sputnik.module.ModuleManager;
import me.retucio.sputnik.module.modules.render.NoRender;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import com.mojang.renderpearl.api.commands.RenderPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(WeatherEffectRenderer.class)
public abstract class WeatherEffectRendererMixin {

    @Unique
    NoRender noRender;

    @Inject(method = "<init>", at = @At("TAIL"))
    public void getModules(CallbackInfo ci) {
        noRender = ModuleManager.INSTANCE.getModuleByClass(NoRender.class);
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void noRenderRainAndSnow(WeatherRenderState renderState, RenderPass renderPass, OitStage oitStage, CallbackInfo ci) {
        if (noRender.isEnabled()) {
            if (!noRender.rain.getValue()) renderState.rainColumns.clear();
            if (!noRender.snow.getValue()) renderState.snowColumns.clear();
        }
    }
}
