package me.retucio.sputnik.module.modules.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import me.retucio.sputnik.mixin.mixins.render.OverlayTextureMixin;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.settings.ColorSetting;
import me.retucio.sputnik.util.Colors;
import net.minecraft.util.ARGB;

import java.awt.*;


/** continúa en:
 * @see OverlayTextureMixin
 */

public class DamageOverlay extends Module {

    private final ColorSetting colorSetting = sgGeneral.add(new ColorSetting(
            "color",
            "color",
            Colors.mainColor,
            false
    ));

    private GpuTextureView texture = null;

    public DamageOverlay() {
        super("superposición de daño",
                "modifica el color en el que se renderiza la superposición de recibir daño",
                Category.RENDER);

        colorSetting.onUpdate(v -> reloadOverlayIfReady());
    }

    @Override
    public void onEnable() {
        reloadOverlayIfReady();
        super.onEnable();
    }

    @Override
    public void onDisable() {
        reloadOverlayIfReady();
        super.onDisable();
    }

    @Override
    public void onTick() {
        if (colorSetting.isRainbow()) reloadOverlayIfReady();
    }

    private void reloadOverlayIfReady() {
        if (texture != null) reloadOverlay(texture);
    }

    // recargar el overlay (superposición)
    public void reloadOverlay(GpuTextureView view) {
        if (mc.gameRenderer == null) return;
        if (this.texture == null) this.texture = view;
        if (this.texture.isClosed()) return;

        int color = isEnabled()
                ? new Color(
                        colorSetting.getR(),
                        colorSetting.getG(),
                        colorSetting.getB(),
                        255 - colorSetting.getA()
                ).getRGB()
                : new Color(255, 0, 0, 178).getRGB();

        // 26.4 ya no tiene DynamicTexture: se sobrescribe la textura GPU del OverlayTexture
        try (NativeImage pixels = new NativeImage(16, 16, false)) {
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    if (y < 8) {
                        pixels.setPixel(x, y, color);
                    } else {
                        int a = (int) ((1.0F - x / 15.0F * 0.75F) * 255.0F);
                        pixels.setPixel(x, y, ARGB.white(a));
                    }
                }
            }
            pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), this.texture.texture());
        }
    }
}
