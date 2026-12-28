package me.retucio.sputnik.util.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import me.retucio.sputnik.Sputnik;

import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.DebugPrimitiveRenderPipelineVariant;
import net.minecraft.client.renderer.pipeline.variant.LineRenderPipelineVariant;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


public class Pipelines {

    static List<RenderPipeline> PIPELINES = new ArrayList<>();

    // 26.2 usa depth invertido (near = 1), así que el LEQUAL de siempre es GREATER_THAN_OR_EQUAL
    private static final DepthStencilState NO_DEPTH = new DepthStencilState(CompareOp.ALWAYS_PASS, false);
    private static final DepthStencilState DEPTH = new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false);

    static final RenderPipeline LINES_PIPELINE = add(copy(RenderPipelines.lines(
            new RenderPipelines.LinesParameters(LineRenderPipelineVariant.SOLID, null)))
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/lines"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
            .withPrimitiveTopology(PrimitiveTopology.LINES)
            .withDepthStencilState(NO_DEPTH)
            .withCull(false).build());

    static final RenderPipeline LINES_CULL_PIPELINE = add(copy(RenderPipelines.lines(
            new RenderPipelines.LinesParameters(LineRenderPipelineVariant.SOLID, null)))
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/lines_cull"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
            .withPrimitiveTopology(PrimitiveTopology.LINES)
            .withDepthStencilState(DEPTH)
            .withCull(true).build());

    static final RenderPipeline QUADS_PIPELINE = add(copy(RenderPipelines.debugPrimitive(
            new RenderPipelines.DebugPrimitiveParameters(DebugPrimitiveRenderPipelineVariant.QUADS, null)))
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/quads"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(NO_DEPTH)
            .withCull(false).build());

    static final RenderPipeline QUADS_CULL_PIPELINE = add(copy(RenderPipelines.debugPrimitive(
            new RenderPipelines.DebugPrimitiveParameters(DebugPrimitiveRenderPipelineVariant.QUADS, null)))
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/quads_cull"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .withDepthStencilState(DEPTH)
            .withCull(false).build());

    static final RenderPipeline TEXT_PIPELINE = add(copy(GuiPipeline.TEXTURED.pipeline())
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
        RenderSystem.getCompiledPipeline(pipeline, net.minecraft.client.renderer.RenderPassLayouts.COLOR_DEPTH.subpass(0));
    }

    private static RenderPipeline.Builder copy(RenderPipeline base) {
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withSnippet(new RenderPipeline.Snippet(
                        base.getShaders(),
                        Optional.of(base.getShaderDefines()),
                        Optional.empty(),
                        null, 0,
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        null,
                        Optional.empty(),
                        0
                ))
                .withLocation(base.getLocation())
                .withCull(base.isCull())
                .withPrimitiveTopology(base.getPrimitiveTopology())
                .withPolygonMode(base.getPolygonMode());
        base.getBindGroupLayouts().forEach(builder::withBindGroupLayout);
        for (int i = 0; i < base.getVertexFormatBindings().size(); i++)
            builder.withVertexBinding(i, base.getVertexFormatBinding(i));
        for (int i = 0; i < base.getColorTargetStates().size(); i++)
            builder.withColorTargetState(i, base.getColorTargetStates().get(i));
        builder.withDepthStencilState(Optional.ofNullable(base.getDepthStencilState()));
        return builder;
    }
}
