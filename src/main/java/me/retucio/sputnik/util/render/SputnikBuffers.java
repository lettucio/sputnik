package me.retucio.sputnik.util.render;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import me.retucio.sputnik.Sputnik;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.RenderType;


/** emula el antiguo Tesselator + RenderType.draw(MeshData), que 26.2 se cargó
 * <p>
 * ahora los vértices se escriben en un StagedVertexBuffer: se pide un draw, se
 * escriben los vértices, se sube todo a la gpu y se dibuja. el ciclo es
 * appendDraw -> upload -> drawFromBuffer -> endDraw; upload() peta si se llama
 * dos veces sin endDraw() de por medio.
 * <p>
 * subimos y dibujamos en cada llamada (en vez de agrupar draws) para mantener el
 * mismo orden de dibujado que antes; es menos eficiente pero se comporta igual.
 */
public class SputnikBuffers {

    private static StagedVertexBuffer buffer;
    private static StagedVertexBuffer.Draw current;

    // lazy: al cargar la clase todavía puede no haber device
    private static StagedVertexBuffer buffer() {
        if (buffer == null) {
            buffer = new StagedVertexBuffer(() -> Sputnik.MOD_ID, RenderType.SMALL_BUFFER_SIZE);
        }
        return buffer;
    }

    public static VertexConsumer begin(VertexFormat format, PrimitiveTopology topology) {
        if (current != null) buffer().endDraw();  // por si quedó un draw a medias

        current = buffer().appendDraw(format, topology);
        return buffer().getVertexBuilder(current);
    }

    public static void draw(RenderType type) {
        if (current == null) return;

        if (!current.isEmpty()) {
            buffer().upload();
            type.prepare().drawFromBuffer(buffer().getExecuteInfo(current));
        }

        buffer().endDraw();
        current = null;
    }

    // devuelve los buffers al pool; una vez por frame
    public static void endFrame() {
        if (buffer == null) return;

        current = null;
        buffer.endFrame();
    }
}
