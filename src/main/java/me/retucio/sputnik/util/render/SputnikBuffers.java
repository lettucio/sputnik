package me.retucio.sputnik.util.render;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import me.retucio.sputnik.Sputnik;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.ArrayList;
import java.util.List;


/** emula el antiguo Tesselator + RenderType.draw(MeshData), que 26.2 se cargó
 * <p>
 * el ciclo del StagedVertexBuffer es appendDraw -> upload -> drawFromBuffer -> endDraw,
 * y hay que respetarlo entero: los vértices no llegan al Draw hasta que upload() cierra
 * el BufferBuilder, y appendDraw() peta después de un upload(). de ahí que draw() sólo
 * encole y sea flush() quien suba y dibuje todo de una.
 * <p>
 * un upload() por caja tampoco vale: cada uno se pilla un buffer de 256 KB del pool que
 * no vuelve hasta el final del frame.
 */
public class SputnikBuffers {

    private static StagedVertexBuffer buffer;
    private static StagedVertexBuffer.Draw current;

    private static final List<QueuedDraw> queue = new ArrayList<>();

    private record QueuedDraw(PreparedRenderType type, StagedVertexBuffer.Draw draw) {}

    // lazy: al cargar la clase todavía puede no haber device
    private static StagedVertexBuffer buffer() {
        if (buffer == null) {
            buffer = new StagedVertexBuffer(() -> Sputnik.MOD_ID, RenderType.SMALL_BUFFER_SIZE);
        }
        return buffer;
    }

    public static VertexConsumer begin(VertexFormat format, PrimitiveTopology topology) {
        current = buffer().appendDraw(format, topology);
        return buffer().getVertexBuilder(current);
    }

    public static void draw(RenderType type) {
        if (current == null) return;

        queue.add(new QueuedDraw(type.prepare(), current));
        current = null;
    }

    /** sube y dibuja lo encolado; hay que llamarlo antes de que el juego pinte el hud */
    public static void flush() {
        if (buffer == null) return;

        current = null;
        if (queue.isEmpty()) return;

        buffer.upload();

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        try (RenderPass pass = encoder.createRenderPass(() -> "sputnik buffers",
                RenderPassLayouts.COLOR_DEPTH,
                Minecraft.getInstance().gameRenderer.mainRenderTarget().getColorTextureView(),
                java.util.Optional.empty(),
                Minecraft.getInstance().gameRenderer.mainRenderTarget().getDepthTextureView(),
                java.util.OptionalDouble.empty())) {
            for (QueuedDraw queued : queue) {
                StagedVertexBuffer.ExecuteInfo info = buffer.getExecuteInfo(queued.draw());
                if (info != null) queued.type().drawFromBuffer(info, pass);
            }
        }
        encoder.submit();

        queue.clear();
        buffer.endDraw();
    }

    // devuelve los buffers al pool; una vez por frame
    public static void endFrame() {
        if (buffer == null) return;

        flush();
        buffer.endFrame();
    }
}
