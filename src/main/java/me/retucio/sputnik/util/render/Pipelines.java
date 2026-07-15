package me.retucio.sputnik.util.render;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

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

    static final RenderPipeline LINES_PIPELINE = add(RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/lines"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
            .withPrimitiveTopology(PrimitiveTopology.LINES)
//            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
//            .withDepthWrite(false)
            .withCull(false)
            .build());

    static final RenderPipeline LINES_CULL_PIPELINE = add(RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/lines_cull"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
            .withPrimitiveTopology(PrimitiveTopology.LINES)
//            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
//            .withDepthWrite(false)
            .withCull(true)
            .build());

    static final RenderPipeline QUADS_PIPELINE = add(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/quads"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
//            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
//            .withBlend(BlendFunction.TRANSLUCENT)
//            .withDepthWrite(false)
            .withCull(false)
            .build());

    static final RenderPipeline QUADS_CULL_PIPELINE = add(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/quads_cull"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
//            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
//            .withBlend(BlendFunction.TRANSLUCENT)
//            .withDepthWrite(false)
            .withCull(false)
            .build());

    static final RenderPipeline TEXT_PIPELINE = add(RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "pipeline/text"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withVertexShader(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "shaders/text.vert"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(Sputnik.MOD_ID, "shaders/text.frag"))
            // 26.2 cambió los samplers por bind groups; ojo: los shaders de text.vert/frag
            // siguen usando uniforms con nombre (u_Texture, u_ProjectionMatrix) y seguramente
            // haya que reescribirlos para que casen con las convenciones nuevas
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
//            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
//            .withDepthWrite(false)
//            .withBlend(BlendFunction.TRANSLUCENT)
            .withCull(false)
            .build());

    public static void init() {
        for (RenderPipeline pipeline : PIPELINES) {
            precompile(pipeline);
        }
    }

    private static RenderPipeline add(RenderPipeline pipeline) {
        PIPELINES.add(pipeline);
        return pipeline;
    }

    public static void precompile(RenderPipeline pipeline) {
        GpuDevice device = RenderSystem.getDevice();
        ResourceManager resources = Minecraft.getInstance().getResourceManager();

        device.precompilePipeline(pipeline, (identifier, shaderType) -> {
            Resource resource = resources.getResource(identifier).get();

            try (InputStream is = resource.open()) {
                return IOUtils.toString(is, StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }
}