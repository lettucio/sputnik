package me.retucio.sputnik.util.render;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.framegraph.FramePass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.resource.RenderTargetDescriptor;
import com.mojang.blaze3d.resource.ResourceHandle;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;

import me.retucio.sputnik.Sputnik;

import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector4f;

import java.util.Optional;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;


/**
 * un shader de post-procesado de pantalla completa reutilizable: aplica un fragment shader sobre
 * el mundo ya renderizado, distorsionándolo o tiñéndolo.
 *
 * @see PostShaders
 */

public class PostShader {

    private static final Identifier SCREENQUAD = Identifier.withDefaultNamespace("core/screentriangle");
    private static final Vector4f NO_CLEAR = new Vector4f(0.0F, 0.0F, 0.0F, 0.0F);
    private static final String INPUT_SAMPLER = "InSampler";

    // copia el objetivo intermedio de vuelta al principal; lo comparten todos los efectos
    private static final RenderPipeline BLIT_PIPELINE = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/post/blit"))
            .withVertexShader(SCREENQUAD)
            .withFragmentShader(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "post/blit"))
            .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .build();

    private final String name;
    private final RenderPipeline pipeline;
    private final FilterMode filter;

    private final @Nullable String uniformBlock;
    private final int uniformSize;
    private @Nullable MappableRingBuffer uniformUbo;

    // 0 sin intentar, 1 ok, -1 falló al compilar (shader roto: no reintentar hasta recarga)
    private int state = 0;
    private static final Map<RenderPipeline, CompiledRenderPipeline> COMPILED = new ConcurrentHashMap<>();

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

        boolean ok;
        try {
            compile(pipeline);
            compile(BLIT_PIPELINE);
            ok = true;
        } catch (RuntimeException e) {
            Sputnik.LOGGER.error("Failed to compile post shader '{}'", name, e);
            ok = false;
        }
        if (ok && uniformBlock != null && uniformUbo == null) {
            // 130 = USAGE_UNIFORM (128) | USAGE_MAP_WRITE (2): se reescribe cada frame
            uniformUbo = new MappableRingBuffer(() -> "sputnik post " + name, 130, uniformSize);
        }
        state = ok ? 1 : -1;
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
        RenderTargetDescriptor swapDesc = new RenderTargetDescriptor(target.width, target.height,
                new RenderTargetDescriptor.TextureProperties(NO_CLEAR, GpuFormat.RGBA8_UNORM),
                RenderTargetDescriptor.TextureProperties.DEFAULT_DEPTH);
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
                RenderPassLayouts.COLOR_ONLY,
                out.getColorTextureView(),
                Optional.empty())) {
            pass.setPipeline(compile(pipeline));
            RenderSystem.bindDefaultUniforms(pass);
            if (uniform != null && uniformBlock != null) pass.setUniform(uniformBlock, uniform);
            pass.setUniform(INPUT_SAMPLER, in.getColorTextureView(), sampler);
            pass.draw(3, 1, 0, 0);
        }
    }

    private static CompiledRenderPipeline compile(RenderPipeline pipeline) {
        return COMPILED.computeIfAbsent(pipeline, key -> {
            var resourceManager = Minecraft.getInstance().getResourceManager();
            var includes = ShaderManager.listAllIncludes(resourceManager);
            ShaderSource source = new ShaderSource() {
                @Override
                public String getShader(Identifier id, ShaderType type) {
                    Identifier location = new FileToIdConverter("shaders", type.getExtension()).idToFile(id);
                    try {
                        return resourceManager.getResourceOrThrow(location).readAllAsString();
                    } catch (java.io.IOException e) {
                        throw new RuntimeException("Failed to load shader " + location, e);
                    }
                }

                @Override
                public ShaderSource.@Nullable CachedIncludeSource getInclude(Identifier id) {
                    return includes.get(id);
                }

                @Override public void close() {
                    includes.values().forEach(ShaderSource.CachedIncludeSource::close);
                }
            };
            try {
                var pending = RenderSystem.getPipelineBuilder()
                        .compilePipeline(key, RenderPassLayouts.COLOR_ONLY.subpass(0), source);
                if (pending == CompiledRenderPipeline.Pending.NULL) {
                    throw new IllegalStateException("Shader pipeline compilation failed: " + key.getLocation());
                }
                return pending.finishCompile();
            } finally {
                source.close();
            }
        });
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
            RenderPipeline.Builder pipelineBuilder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/post/" + name))
                    .withVertexShader(SCREENQUAD)
                    .withFragmentShader(fragmentShader)
                    .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
                    .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                    .withColorTargetState(ColorTargetState.DEFAULT);
            if (uniformBlock != null) {
                pipelineBuilder.withBindGroupLayout(
                        BindGroupLayout.builder().withUniform(uniformBlock, UniformType.UNIFORM_BUFFER).build());
            }
            RenderPipeline pipeline = pipelineBuilder.build();

            return PostShaders.register(new PostShader(name, pipeline, filter, uniformBlock, uniformSize));
        }
    }
}
