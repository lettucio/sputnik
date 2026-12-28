package me.retucio.sputnik.util.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import me.retucio.sputnik.Sputnik;
import me.retucio.sputnik.mixin.accessors.RenderSetupAccessor;
import me.retucio.sputnik.mixin.accessors.RenderTypeAccessor;
import me.retucio.sputnik.module.modules.render.GlintPlus;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.*;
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

    private static Identifier glintTexture(String name) {
        return Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "textures/misc/glint_" + name.toLowerCase() + ".png");
    }

    private static RenderType buildGlintRenderType(String name) {
        return RenderType.create(
                "glint_" + name,
                RenderSetup.nonOitBuilder(RenderPipelines.GLINT)
                        .withTexture("Sampler0", glintTexture(name))
                        .setTextureTransform(TextureTransform.GLINT_TEXTURING)
                        .createRenderSetup()
        );
    }

    private static RenderType buildGlintTranslucentRenderType(String name) {
        return RenderType.create(
                "glint_translucent_" + name,
                RenderSetup.nonOitBuilder(RenderPipelines.GLINT)
                        .withTexture("Sampler0", glintTexture(name))
                        .setTextureTransform(TextureTransform.GLINT_TEXTURING)
                        .createRenderSetup()
        );
    }

    private static RenderType buildEntityGlintRenderType(String name) {
        return RenderType.create(
                "entity_glint_" + name,
                RenderSetup.nonOitBuilder(RenderPipelines.GLINT)
                        .withTexture("Sampler0", glintTexture(name))
                        .setTextureTransform(TextureTransform.ENTITY_GLINT_TEXTURING)
                        .createRenderSetup()
        );
    }

    private static final Map<String, RenderType> ARMOR_GLINT_TYPES = new ConcurrentHashMap<>();
    private static final Map<ItemGlintKey, RenderType> ITEM_GLINT_TYPES = new ConcurrentHashMap<>();

    public static RenderType itemGlint(String name, RenderType original, Identifier itemAtlas) {
        RenderSetup originalSetup = ((RenderTypeAccessor) (Object) original).getState();
        Function<@org.jspecify.annotations.Nullable OitStage, @org.jspecify.annotations.Nullable RenderPipeline> provider =
                ((RenderSetupAccessor) (Object) originalSetup).getPipelineProvider();

        return ITEM_GLINT_TYPES.computeIfAbsent(new ItemGlintKey(name, provider, itemAtlas), key -> {
            RenderSetup.RenderSetupBuilder setup = RenderSetup
                    .builder(provider)
                    .withTexture("Sampler0", itemAtlas)
                    .withTexture("GlintSampler", glintTexture(name))
                    .setTextureTransform(((RenderSetupAccessor) (Object) originalSetup).getTextureTransform())
                    .useLightmap()
                    .useOverlay()
                    .affectsCrumbling()
                    .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE);

            if (original.sortOnUpload()) setup.sortOnUpload();
            if (original.forceSolidModelPhase()) setup.withForcedSolidModelPhase();

            return RenderType.create("sputnik_item_glint_" + name, setup.createRenderSetup());
        });
    }

    private record ItemGlintKey(String color, Function<@org.jspecify.annotations.Nullable OitStage, @org.jspecify.annotations.Nullable RenderPipeline> pipeline,
                                Identifier atlas) { }

    public static RenderType armorEntityGlint(String name, Identifier armorTexture) {
        return ARMOR_GLINT_TYPES.computeIfAbsent(name + ":" + armorTexture, key ->
                buildArmorEntityGlintRenderType(name, armorTexture));
    }

    private static RenderType buildArmorEntityGlintRenderType(String name, Identifier armorTexture) {
        return RenderType.create(
                "armor_glint_" + name,
                RenderSetup.nonOitBuilder(RenderPipelines.entity(
                        new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.ARMOR_CUTOUT_NO_CULL_GLINT, null)))
                        .withTexture("Sampler0", armorTexture)
                        .withTexture("GlintSampler", glintTexture(name))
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
