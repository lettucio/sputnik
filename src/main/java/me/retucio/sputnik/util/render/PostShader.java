package me.retucio.sputnik.util.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.framegraph.FramePass;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.resource.RenderTargetDescriptor;
import com.mojang.blaze3d.resource.ResourceHandle;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;

import me.retucio.sputnik.Sputnik;

import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector4f;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Consumer;


/**
 * un shader de post-procesado de pantalla completa reutilizable: aplica un fragment shader sobre
 * el mundo ya renderizado, distorsionándolo o tiñéndolo.
 *
 * @see PostShaders
 */

public class PostShader {

    private static final Identifier SCREENQUAD = Identifier.withDefaultNamespace("core/screenquad");
    private static final Vector4f NO_CLEAR = new Vector4f(0.0F, 0.0F, 0.0F, 0.0F);
    private static final String INPUT_SAMPLER = "InSampler";

    // copia el objetivo intermedio de vuelta al principal; lo comparten todos los efectos
    private static final RenderPipeline BLIT_PIPELINE = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/post/blit"))
            .withVertexShader(SCREENQUAD)
            .withFragmentShader(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "post/blit"))
            .withBindGroupLayout(BindGroupLayout.builder().withSampler(INPUT_SAMPLER).build())
            .build();

    private final String name;
    private final RenderPipeline pipeline;
    private final FilterMode filter;

    private final @Nullable String uniformBlock;
    private final int uniformSize;
    private @Nullable MappableRingBuffer uniformUbo;

    // 0 sin intentar, 1 ok, -1 falló al compilar (shader roto: no reintentar hasta recarga)
    private int state = 0;

    private PostShader(String name, RenderPipeline pipeline, FilterMode filter,
                       @Nullable String uniformBlock, int uniformSize) {
        this.name = name;
        this.pipeline = pipeline;
        this.filter = filter;
        this.uniformBlock = uniformBlock;
        this.uniformSize = uniformSize;
    }

    public static Builder builder(String name, Identifier fragmentShader) {
        return new Builder(name, fragmentShader);
    }

    /** lo llama {@link PostShaders#reload} al recargar recursos, cuando la caché de pipelines se vacía. */
    void markDirty() {
        state = 0;
    }

    private boolean ensureReady() {
        if (state != 0) return state == 1;

        boolean ok = RenderSystem.getDevice().precompilePipeline(pipeline).isValid()
                && RenderSystem.getDevice().precompilePipeline(BLIT_PIPELINE).isValid();
        if (ok && uniformBlock != null && uniformUbo == null) {
            // 130 = USAGE_UNIFORM (128) | USAGE_MAP_WRITE (2): se reescribe cada frame
            uniformUbo = new MappableRingBuffer(() -> "sputnik post " + name, 130, uniformSize);
        }
        state = ok ? 1 : -1;
        if (!ok) Sputnik.LOGGER.error("no se pudo compilar el shader de post '{}'", name);
        return ok;
    }

    /**
     * aplica el efecto sobre el objetivo dado in situ.
     *
     * @param pool     el pool de recursos del {@code GameRenderer}, para los objetivos intermedios
     * @param uniforms rellena el bloque de uniforms del frame (en el orden del std140); {@code null}
     *                 si el shader no declara bloque
     */
    public void render(RenderTarget target, GraphicsResourceAllocator pool, @Nullable Consumer<Std140Builder> uniforms) {
        if (!ensureReady()) return;

        FrameGraphBuilder frame = new FrameGraphBuilder();
        ResourceHandle<RenderTarget> mainHandle = frame.importExternal(name + "_main", target);
        RenderTargetDescriptor swapDesc = new RenderTargetDescriptor(
                target.width, target.height, true, NO_CLEAR, GpuFormat.RGBA8_UNORM);
        ResourceHandle<RenderTarget> swapHandle = frame.createInternal(name + "_swap", swapDesc);

        // pasada del efecto: main -> swap
        FramePass effectPass = frame.addPass(name);
        effectPass.reads(mainHandle);
        ResourceHandle<RenderTarget> swapWrite = effectPass.readsAndWrites(swapHandle);
        effectPass.executes(() -> {
            if (uniformUbo != null && uniforms != null) {
                try (GpuBufferSlice.MappedView view = uniformUbo.currentBuffer().map(false, true)) {
                    uniforms.accept(Std140Builder.intoBuffer(view.data()));
                }
            }
            draw(pipeline, mainHandle.get(), swapWrite.get(),
                    uniformUbo != null ? uniformUbo.currentBuffer() : null);
            if (uniformUbo != null) uniformUbo.rotate();
        });

        // pasada de blit: swap -> main
        FramePass blitPass = frame.addPass(name + "_blit");
        blitPass.reads(swapWrite);
        ResourceHandle<RenderTarget> mainWrite = blitPass.readsAndWrites(mainHandle);
        blitPass.executes(() -> draw(BLIT_PIPELINE, swapWrite.get(), mainWrite.get(), null));

        frame.execute(pool);
    }

    private void draw(RenderPipeline pipeline, RenderTarget in, RenderTarget out, @Nullable GpuBuffer uniform) {
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(filter);

        try (RenderPass pass = encoder.createRenderPass(
                () -> "sputnik post " + name,
                out.getColorTextureView(),
                Optional.empty(),
                out.useDepth ? out.getDepthTextureView() : null,
                OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            if (uniform != null && uniformBlock != null) pass.setUniform(uniformBlock, uniform);
            pass.bindTexture(INPUT_SAMPLER, in.getColorTextureView(), sampler);
            pass.draw(3, 1, 0, 0);
        }
    }


    public static class Builder {

        private final String name;
        private final Identifier fragmentShader;
        private FilterMode filter = FilterMode.NEAREST;
        private @Nullable String uniformBlock;
        private int uniformSize;

        private Builder(String name, Identifier fragmentShader) {
            this.name = name;
            this.fragmentShader = fragmentShader;
        }

        /** declara el bloque de uniforms std140 del shader; el tamaño se saca con {@code Std140SizeCalculator}. */
        public Builder uniforms(String block, int std140Size) {
            this.uniformBlock = block;
            this.uniformSize = std140Size;
            return this;
        }

        /** filtrado del sampler de entrada; {@link FilterMode#NEAREST} por defecto. */
        public Builder filter(FilterMode filter) {
            this.filter = filter;
            return this;
        }

        public PostShader build() {
            BindGroupLayout.Builder layout = BindGroupLayout.builder().withSampler(INPUT_SAMPLER);
            if (uniformBlock != null) layout.withUniform(uniformBlock, UniformType.UNIFORM_BUFFER);

            RenderPipeline pipeline = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/post/" + name))
                    .withVertexShader(SCREENQUAD)
                    .withFragmentShader(fragmentShader)
                    .withBindGroupLayout(layout.build())
                    .build();

            return PostShaders.register(new PostShader(name, pipeline, filter, uniformBlock, uniformSize));
        }
    }
}
