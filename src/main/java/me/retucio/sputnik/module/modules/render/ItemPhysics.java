package me.retucio.sputnik.module.modules.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.retucio.sputnik.event.render.ApplyTransformationEvent;
import me.retucio.sputnik.event.render.RenderItemEntityEvent;
import me.retucio.sputnik.mixin.accessors.ItemStackRenderStateAccessor;
import me.retucio.sputnik.mixin.accessors.LayerRenderStateAccessor;
import me.retucio.sputnik.module.Category;
import me.retucio.sputnik.module.Module;
import me.retucio.sputnik.module.setting.SettingGroup;
import me.retucio.sputnik.module.setting.settings.BooleanSetting;
import com.github.retucio.neutrino.EventListener;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.List;

public class ItemPhysics extends Module {

    private static final float PIXEL_SIZE = 1f / 16f;

    private final BooleanSetting randomRotation = sgGeneral.add(new BooleanSetting(
            "rotación aleatoria",
            "añade una rotación aleatoria a cada objeto",
            true
    ));

    private final RandomSource random = RandomSource.createThreadLocalInstance();
    private boolean skipTransformation;

    public ItemPhysics() {
        super("física de objetos", "aplica física a los objetos en el suelo", Category.RENDER);
    }

    @EventListener
    private void onRenderItemEntity(RenderItemEntityEvent event) {
        event.cancel();

        if (event.renderState.item.isEmpty() || event.itemEntity == null) return;

        PoseStack matrices = event.matrixStack;
        random.setSeed(event.itemEntity.getId() * 0x53505554L);

        var accessor = (ItemStackRenderStateAccessor) event.renderState.item;
        for (int i = 0; i < accessor.getActiveLayerCount(); i++) {
            ItemStackRenderState.LayerRenderState layer = accessor.getLayers()[i];
            ModelInfo info = getInfo(((LayerRenderStateAccessor) layer).sputnik$getQuads().all());

            matrices.pushPose();
            applyTransformation(matrices, ((LayerRenderStateAccessor) layer).sputnik$getTransform());
            matrices.translate(0, info.offsetY, 0);
            offsetInWater(matrices, event.itemEntity);

            if (info.flat) {
                matrices.rotate(Axis.XP.rotationDegrees(90));
                matrices.translate(0, 0, info.offsetZ);
            }

            if (randomRotation.getValue()) {
                var axis = Axis.YP;
                var x = 0.5f; var y = 0.0f; var z = 0.5f;

                if (info.flat) {
                    axis = Axis.ZP;
                    y = 0.5f; z = 0.0f;
                }

                float degrees = (random.nextFloat() * 2 - 1) * 90;
                matrices.translate(x, y, z);
                matrices.rotate(axis.rotationDegrees(degrees));
                matrices.translate(-x, -y, -z);
            }

            renderLayer(event, info);
            matrices.popPose();
        }
    }

    @EventListener
    private void onApplyTransformation(ApplyTransformationEvent event) {
        if (skipTransformation) {
            event.cancel();
        }
    }

    private void renderLayer(RenderItemEntityEvent event, ModelInfo info) {
        PoseStack matrices = event.matrixStack;
        skipTransformation = true;

        for (int j = 0; j < event.renderState.count; j++) {
            matrices.pushPose();

            if (j > 0) {
                float x = (random.nextFloat() * 2 - 1) * 0.25f;
                float z = (random.nextFloat() * 2 - 1) * 0.25f;
                translate(matrices, info, x, 0, z);
            }

            event.renderState.item.submit(matrices, event.renderCommandQueue, event.light, OverlayTexture.NO_OVERLAY, event.renderState.outlineColor);
            matrices.popPose();

            float y = Math.max(random.nextFloat() * PIXEL_SIZE, PIXEL_SIZE / 2f);
            translate(matrices, info, 0, y, 0);
        }

        skipTransformation = false;
    }

    private void translate(PoseStack matrices, ModelInfo info, float x, float y, float z) {
        if (info.flat) {
            float temp = y; y = z; z = -temp;
        }
        matrices.translate(x, y, z);
    }

    private void applyTransformation(PoseStack matrices, ItemTransform transform) {
        transform = new ItemTransform(
                transform.rotation(),
                new Vector3f(transform.translation().x(), 0, transform.translation().z()),
                transform.scale()
        );
        transform.apply(false, matrices.last());
    }

    private void offsetInWater(PoseStack matrices, ItemEntity entity) {
        if (entity.isInWater()) {
            matrices.translate(0, 0.333f, 0);
        }
    }

    private ModelInfo getInfo(List<net.minecraft.client.resources.model.geometry.BakedQuad> quads) {
        float minX = Float.MAX_VALUE, maxX = Float.MIN_VALUE;
        float minY = Float.MAX_VALUE, maxY = Float.MIN_VALUE;
        float minZ = Float.MAX_VALUE, maxZ = Float.MIN_VALUE;

        for (var quad : quads) {
            for (int i = 0; i < 4; i++) {
                Vector3fc vec = quad.position(i);
                minY = Math.min(minY, vec.y()); maxY = Math.max(maxY, vec.y());
                minZ = Math.min(minZ, vec.z()); maxZ = Math.max(maxZ, vec.z());
                minX = Math.min(minX, vec.x()); maxX = Math.max(maxX, vec.x());
            }
        }

        if (minX == Float.MAX_VALUE) minX = 0;
        if (minY == Float.MAX_VALUE) minY = 0;
        if (minZ == Float.MAX_VALUE) minZ = 0;
        if (maxX == Float.MIN_VALUE) maxX = 1;
        if (maxY == Float.MIN_VALUE) maxY = 1;
        if (maxZ == Float.MIN_VALUE) maxZ = 1;

        float x = maxX - minX, y = maxY - minY, z = maxZ - minZ;
        boolean flat = (x > PIXEL_SIZE && y > PIXEL_SIZE && z <= PIXEL_SIZE);

        return new ModelInfo(flat, 0.5f - minY, -maxZ);
    }

    private record ModelInfo(boolean flat, float offsetY, float offsetZ) {}
}
