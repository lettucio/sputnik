package me.retucio.sputnik.util.render;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;

import me.retucio.sputnik.Sputnik;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.apache.commons.io.IOUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;


public class Pipelines {

    static List<RenderPipeline> PIPELINES = new ArrayList<>();

    // 26.2 usa depth invertido (near = 1), así que el LEQUAL de siempre es GREATER_THAN_OR_EQUAL
    private static final DepthStencilState NO_DEPTH = new DepthStencilState(CompareOp.ALWAYS_PASS, false);
    private static final DepthStencilState DEPTH = new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false);

    static final RenderPipeline LINES_PIPELINE = add(copy(RenderPipelines.LINES)
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/lines"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
            .withPrimitiveTopology(PrimitiveTopology.LINES)
            .withDepthStencilState(NO_DEPTH)
            .withCull(false).build());

    static final RenderPipeline LINES_CULL_PIPELINE = add(copy(RenderPipelines.LINES)
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/lines_cull"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
            .withPrimitiveTopology(PrimitiveTopology.LINES)
            .withDepthStencilState(DEPTH)
            .withCull(true).build());

    static final RenderPipeline QUADS_PIPELINE = add(copy(RenderPipelines.DEBUG_QUADS)
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/quads"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(NO_DEPTH)
            .withCull(false).build());

    static final RenderPipeline QUADS_CULL_PIPELINE = add(copy(RenderPipelines.DEBUG_QUADS)
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/quads_cull"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(DEPTH)
            .withCull(false).build());

    static final RenderPipeline TEXT_PIPELINE = add(copy(RenderPipelines.GUI_TEXTURED)
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/text"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withVertexShader(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "shaders/text.vert"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "shaders/text.frag"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withDepthStencilState(NO_DEPTH)
            .withCull(false).build());

    public static void init() {
        for (RenderPipeline pipeline : PIPELINES) precompile(pipeline);
    }

    private static RenderPipeline add(RenderPipeline pipeline) {
        PIPELINES.add(pipeline);
        return pipeline;
    }

    public static void precompile(RenderPipeline pipeline) {
        // Pipeline compilation is lazy in 26.3; RenderPass resolves it from its RenderPipeline.
    }

    private static RenderPipeline.Builder copy(RenderPipeline base) {
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(base.getLocation())
                .withCull(base.isCull())
                .withPrimitiveTopology(base.getPrimitiveTopology())
                .withPolygonMode(base.getPolygonMode());
        base.getShaders().forEach((type, shader) -> {
            if (type == ShaderType.VERTEX) builder.withVertexShader(shader);
            else if (type == ShaderType.FRAGMENT) builder.withFragmentShader(shader);
        });
        base.getBindGroupLayouts().forEach(builder::withBindGroupLayout);
        for (int i = 0; i < base.getVertexFormatBindings().size(); i++)
            builder.withVertexBinding(i, base.getVertexFormatBinding(i));
        for (int i = 0; i < base.getColorTargetStates().size(); i++)
            builder.withColorTargetState(i, base.getColorTargetStates().get(i));
        builder.withDepthStencilState(java.util.Optional.ofNullable(base.getDepthStencilState()));
        return builder;
    }
}
