package me.retucio.sputnik.util.render;

import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.module.modules.render.GlintPlus;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


/** utilidad para crear RenderTypes de glint con color personalizado
 * @see GlintPlus
 * yoinkeado de: https://github.com/Pepperoni-Jabroni/NoMorePurple/blob/main/src/main/java/pepjebs/no_more_purple/client/GlintRenderLayer.java
 * (y actualizado)
 */

public class GlintRenderType {

    public static final List<RenderType> glintColor = newRenderList(GlintRenderType::buildGlintRenderType);
    public static final List<RenderType> entityGlintColor = newRenderList(GlintRenderType::buildEntityGlintRenderType);
    public static final List<RenderType> glintTranslucentColor = newRenderList(GlintRenderType::buildGlintTranslucentRenderType);

    private static List<RenderType> newRenderList(Function<String, RenderType> func) {
        ArrayList<RenderType> list = new ArrayList<>(DyeColor.values().length + 2);

        for (DyeColor color : DyeColor.values())
            list.add(func.apply(color.name()));

        list.add(func.apply("rainbow"));
        list.add(func.apply("none"));

        return list;
    }

    private static RenderType buildGlintRenderType(String name) {
        final Identifier res = Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "textures/misc/glint_" + name.toLowerCase() + ".png");
        return RenderType.create(
                "glint_" + name,
                RenderSetup.builder(RenderPipelines.GLINT)
                        .withTexture("Sampler0", res)
                        .setTextureTransform(TextureTransform.GLINT_TEXTURING)
                        .createRenderSetup()
        );
    }

    private static RenderType buildGlintTranslucentRenderType(String name) {
        final Identifier res = Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "textures/misc/glint_" + name.toLowerCase() + ".png");
        return RenderType.create(
                "glint_translucent_" + name,
                RenderSetup.builder(RenderPipelines.GLINT)
                        .withTexture("Sampler0", res)
                        .setTextureTransform(TextureTransform.GLINT_TEXTURING)
                        .createRenderSetup()
        );
    }

    private static RenderType buildEntityGlintRenderType(String name) {
        final Identifier res = Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "textures/misc/glint_" + name.toLowerCase() + ".png");
        return RenderType.create(
                "entity_glint_" + name,
                RenderSetup.builder(RenderPipelines.GLINT)
                        .withTexture("Sampler0", res)
                        .setTextureTransform(TextureTransform.ENTITY_GLINT_TEXTURING)
                        .createRenderSetup()
        );
    }

    private static final Map<String, RenderType> ARMOR_GLINT_TYPES = new ConcurrentHashMap<>();
    private static final Map<ItemGlintKey, RenderType> ITEM_GLINT_TYPES = new ConcurrentHashMap<>();

    public static RenderType itemGlint(String name, RenderType original, Identifier itemAtlas) {
        return ITEM_GLINT_TYPES.computeIfAbsent(new ItemGlintKey(name, original.pipeline(), itemAtlas), key -> {
            Identifier glintTexture = Identifier.fromNamespaceAndPath(
                    Sputnik.MOD_ID, "textures/misc/glint_" + name.toLowerCase() + ".png");
            RenderSetup.RenderSetupBuilder setup = RenderSetup.builder(original.pipeline())
                    .withTexture("Sampler0", itemAtlas)
                    .withTexture("GlintSampler", glintTexture)
                    .setTextureTransform(TextureTransform.GLINT_TEXTURING)
                    .useLightmap()
                    .useOverlay()
                    .affectsCrumbling()
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE);

            if (original.pipeline() == RenderPipelines.ITEM_TRANSLUCENT_GLINT
                    || original.pipeline() == RenderPipelines.ITEM_TRANSLUCENT_GLINT_SPECIAL) {
                OitPipelineSet oit = original.pipeline() == RenderPipelines.ITEM_TRANSLUCENT_GLINT_SPECIAL
                        ? RenderPipelines.OIT_ITEM_GLINT_SPECIAL : RenderPipelines.OIT_ITEM_GLINT;
                setup.setOitPipelines(oit).sortOnUpload();
            } else if (original.pipeline() == RenderPipelines.ITEM_CUTOUT_GLINT_SPECIAL) {
                setup.setOitPipelines(RenderPipelines.OIT_ITEM_GLINT_SPECIAL);
            }

            return RenderType.create("sputnik_item_glint_" + name, setup.createRenderSetup());
        });
    }

    private record ItemGlintKey(String color, com.mojang.renderpearl.api.pipeline.RenderPipeline pipeline,
                                Identifier atlas) { }

    public static RenderType armorEntityGlint(String name, Identifier armorTexture) {
        return ARMOR_GLINT_TYPES.computeIfAbsent(name + ":" + armorTexture, key ->
                buildArmorEntityGlintRenderType(name, armorTexture));
    }

    private static RenderType buildArmorEntityGlintRenderType(String name, Identifier armorTexture) {
        final Identifier res = Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "textures/misc/glint_" + name.toLowerCase() + ".png");
        return RenderType.create(
                "armor_glint_" + name,
                RenderSetup.builder(RenderPipelines.ARMOR_CUTOUT_NO_CULL_GLINT)
                        .withTexture("Sampler0", armorTexture)
                        .withTexture("GlintSampler", res)
                        .setTextureTransform(TextureTransform.ARMOR_ENTITY_GLINT_TEXTURING)
                        .useLightmap()
                        .useOverlay()
                        .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                        .affectsCrumbling()
                        .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                        .createRenderSetup()
        );
    }
}
