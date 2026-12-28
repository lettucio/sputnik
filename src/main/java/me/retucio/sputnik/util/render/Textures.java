package me.retucio.sputnik.util.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import me.retucio.sputnik.Sputnik;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.util.ArrayList;
import java.util.List;


public class Textures {

    public static final Minecraft mc = Minecraft.getInstance();

    public static final List<Identifier> textures = new ArrayList<>();

    public static final Identifier SEARCH_BAR_FILTER = texture("gui/filter_icon");

    public static Identifier texture(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "textures/" + path + ".png");
        textures.add(id);
        return id;
    }

    /** registra una imagen en memoria usando el sistema de texturas de 26.4 (sin DynamicTexture). */
    public static TextureResources registerImage(Identifier id, NativeImage image, FilterMode filter) {
        TextureResources resources = TextureResources.from2dImage(
                () -> id.toString(), image,
                RenderSystem.getSamplerCache().getClampToEdge(filter)
        );
        mc.getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
        return resources;
    }

    public static void releaseImage(Identifier id, TextureResources resources) {
        mc.getTextureManager().release(id);
        if (resources != null) resources.close();
    }

    public static boolean register(Identifier id) {
        if (!textures.contains(id)) textures.add(id);
        try {
            Resource resource = mc.getResourceManager().getResource(id).orElseThrow();
            try (NativeImage image = NativeImage.read(resource.open())) {
                registerImage(id, image, FilterMode.LINEAR);
            }
            return true;
        } catch (Exception e) {
            Sputnik.LOGGER.error("Failed to load texture: {}", id, e);
            return false;
        }
    }

    public static void init() {
        for (Identifier id : textures) {
            register(id);
        }
    }
}
