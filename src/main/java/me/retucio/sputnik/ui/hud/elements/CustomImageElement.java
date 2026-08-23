package me.retucio.sputnik.ui.hud.elements;

import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.module.ModuleManager;
import me.retucio.sputnik.module.modules.client.Hud;
import me.retucio.sputnik.ui.hud.ImageHudElement;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.function.Supplier;


public class CustomImageElement extends ImageHudElement {

    public CustomImageElement() {
        super("customimage", 200, 200);
        reloadTexture();
    }

    @Override
    protected String getImagePath() {
        Hud hud = ModuleManager.INSTANCE.getModuleByClass(Hud.class);
        if (hud != null && hud.customImagePath != null && !hud.customImagePath.getValue().isEmpty()) {
            return hud.customImagePath.getValue();
        }
        return "";
    }

    @Override
    public void reloadTexture() {
        textureLoaded = false;
        String imagePath = getImagePath();
        if (imagePath == null || imagePath.isEmpty()) {
            return;
        }

        File file = new File(imagePath);
        if (!file.exists() || !file.isFile()) {
            Sputnik.LOGGER.error(Component.translatable(
                    "sputnik.hud.error.texture", getId(), "file not found: " + imagePath).getString()
            );
            return;
        }

        try (InputStream stream = new FileInputStream(file)) {
            NativeImage image = NativeImage.read(stream);

            if (texture != null) texture.close();
            mc.getTextureManager().getTexture(textureId);
            mc.getTextureManager().release(textureId);

            Supplier<String> nameSupplier = () -> textureId.toString();
            texture = new DynamicTexture(nameSupplier, image);

            this.imageWidth = image.getWidth();
            this.imageHeight = image.getHeight();
            this.w = imageWidth;
            this.h = imageHeight;

            mc.getTextureManager().register(textureId, texture);
            textureLoaded = true;

            Sputnik.LOGGER.info(Component.translatable("sputnik.hud.info.textureloaded", getId()).getString());
        } catch (Exception e) {
            Sputnik.LOGGER.error(Component.translatable(
                    "sputnik.hud.error.texture", getId(), e.getMessage()).getString()
            );
        }
    }

    @Override
    public List<Component> getTooltip() {
        return List.of(
                Component.translatable("sputnik.hud.element.customimage.name"),
                Component.translatable("sputnik.hud.element.customimage.desc")
        );
    }
}