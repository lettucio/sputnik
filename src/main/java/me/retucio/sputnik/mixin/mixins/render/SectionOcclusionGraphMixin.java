package me.retucio.sputnik.mixin.mixins.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import me.retucio.sputnik.util.CameraUtil;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

import java.util.Queue;
import java.util.function.Consumer;

@Mixin(SectionOcclusionGraph.class)
public abstract class SectionOcclusionGraphMixin {

    @WrapMethod(method = "runUpdates")
    private void disableSmartCullClippingCamera(SectionOcclusionGraph.GraphStorage storage, Vec3 cameraPos, Queue<SectionOcclusionGraph.Node> queue, boolean smartCull, Consumer<SectionRenderDispatcher.RenderSection> onSectionAdded, LongOpenHashSet emptySections, LongOpenHashSet loadedChunks, Operation<Void> original) {
        original.call(storage, cameraPos, queue,
                CameraUtil.isClippingCamera() ? false : smartCull,
                onSectionAdded, emptySections, loadedChunks);
    }
}
