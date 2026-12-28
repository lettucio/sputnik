package me.retucio.sputnik.ui.hud;

import me.retucio.sputnik.util.I18nUtil;
import com.mojang.blaze3d.platform.NativeImage;
import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.module.modules.client.Hud;
import me.retucio.sputnik.util.ChatUtil;
import me.retucio.sputnik.util.Colors;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import me.retucio.sputnik.util.render.Textures;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;


import java.io.InputStream;


public abstract class ImageHudElement extends HudElement {

    protected Identifier textureId;
    protected int imageWidth = 64;
    protected int imageHeight = 64;
    protected boolean textureLoaded = false;
    protected TextureResources texture;

    public ImageHudElement(String id, int defaultX, int defaultY) {
        super(id, defaultX, defaultY);
        this.textureId = Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "textures/" + id);
        this.w = imageWidth;
        this.h = imageHeight;
    }

    protected abstract String getImagePath();

    public void reloadTexture() {
        textureLoaded = false;
        String imagePath = getImagePath();
        if (imagePath == null || imagePath.isEmpty()) {
            return;
        }

        try {
            // cargar
            Identifier resourceId = Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, imagePath);
            try (InputStream stream = mc.getResourceManager().getResource(resourceId).get().open()) {
                NativeImage image = NativeImage.read(stream);

                // deshacerse de la textura vieja
                Textures.releaseImage(textureId, texture);

                this.imageWidth = image.getWidth();
                this.imageHeight = image.getHeight();
                this.w = imageWidth;
                this.h = imageHeight;

                // crear la textura nueva
                texture = Textures.registerImage(textureId, image, FilterMode.LINEAR);
                image.close();
                textureLoaded = true;

                Sputnik.LOGGER.info(Component.translatable("sputnik.hud.info.textureloaded", getId()).getString());
            }
        } catch (Exception e) {
            Sputnik.LOGGER.error(Component.translatable("sputnik.hud.error.texture", getId(), e.getMessage()).getString());
            e.printStackTrace();
        }
    }

    @Override
    public void renderInGame(GuiGraphicsExtractor gui, float delta, Hud hud) {
        if (getImagePath() == null || getImagePath().isEmpty()) {
            return;
        }
        if (!textureLoaded || !isVisible()) {
            return;
        }

        gui.blit(
                GuiPipeline.TEXTURED,
                textureId,
                x, y,
                0, 0,
                imageWidth, imageHeight,
                imageWidth, imageHeight
        );
    }

    @Override
    public void renderInEditor(GuiGraphicsExtractor gui, Hud hud) {
        w = imageWidth;
        h = imageHeight;

        drawEditorBackground(gui);

        if (textureLoaded) {
            gui.blit(
                    GuiPipeline.TEXTURED,
                    textureId,
                    x, y,
                    0, 0,
                    imageWidth, imageHeight,
                    imageWidth, imageHeight
            );
        } else {
            String placeholder = I18nUtil.fmt("sputnik.hud.placeholder.image", "imagen: %s", getId());
            int textWidth = mc.font.width(placeholder);
            int textX = x + Math.max(0, (w - textWidth) / 2);
            int textY = y + Math.max(0, (h - mc.font.lineHeight) / 2);
            gui.text(mc.font, placeholder, textX, textY, -1, true);
        }
    }

    protected void drawEditorBackground(GuiGraphicsExtractor gui) {
        int bgColor = visible ? Colors.visibleHudElementColor.getRGB() : Colors.disabledHudElementColor.getRGB();
        int outlineColor = HudEditor.INSTANCE != null && HudEditor.INSTANCE.isSelected(this)
                ? Colors.selectedHudElementOutlineColor.getRGB()
                : Colors.unselectedHudElementOutlineColor.getRGB();

        // fondo
        gui.fill(x - 1, y - 1, x + w + 1, y + h + 1, bgColor);

        // contorno
        gui.fill(x - 1, y - 1, x + w + 1, y, outlineColor);
        gui.fill(x - 1, y + h, x + w + 1, y + h + 1, outlineColor);
        gui.fill(x - 1, y, x, y + h, outlineColor);
        gui.fill(x + w, y, x + w + 1, y + h, outlineColor);
    }
}