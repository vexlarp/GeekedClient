package org.geek.geeked.client.sky;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import org.geek.geeked.client.GeekedConfig;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class BlossomSky {
    public static final RenderPipeline PIPELINE = RenderPipelines.register(
        RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Identifier.of("geeked", "pipeline/blossom"))
            .withVertexShader(Identifier.of("geeked", "core/blossom"))
            .withFragmentShader(Identifier.of("geeked", "core/blossom"))
            .withBlend(com.mojang.blaze3d.pipeline.BlendFunction.TRANSLUCENT).withDepthWrite(false).withCull(false)
            .withVertexFormat(VertexFormats.POSITION, VertexFormat.DrawMode.TRIANGLES).build()
    );
    private static final Matrix4f IDENTITY = new Matrix4f();
    private static final Vector3f ZERO = new Vector3f();
    private static final Mesh[] CACHE = new Mesh[2];

    private record Mesh(GpuBuffer points, GpuBuffer indices, int count) {
        static Mesh create(int grid) {
            var data = new SkyGrid(grid);
            var device = RenderSystem.getDevice();
            var points = device.createBuffer(() -> "Geeked sky", GpuBuffer.USAGE_VERTEX, data.points);
            try {
                var indices = device.createBuffer(() -> "Geeked sky indices", GpuBuffer.USAGE_INDEX, data.indices);
                return new Mesh(points, indices, data.count);
            } catch (RuntimeException | Error failure) {
                points.close();
                throw failure;
            }
        }
    }

    private BlossomSky() {}

    public static void close() {
        for (int i = 0; i < CACHE.length; i++) {
            Mesh mesh = CACHE[i];
            if (mesh != null) {
                CACHE[i] = null;
                mesh.points.close();
                mesh.indices.close();
            }
        }
    }

    public static void render(MatrixStack matrices, float alpha) {
        int quality = GeekedConfig.lightSky() ? 1 : 0;
        Mesh mesh = CACHE[quality];
        if (mesh == null) {
            mesh = CACHE[quality] = Mesh.create(quality == 1 ? SkyGrid.STREAM : SkyGrid.FULL);
        }
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            modelView.mul(matrices.peek().getPositionMatrix());
            var colour = new Vector4f(GeekedConfig.moonScale, quality, GeekedConfig.petals, alpha);
            var uniforms = RenderSystem.getDynamicUniforms().write(modelView, colour, ZERO, IDENTITY);
            var target = MinecraftClient.getInstance().getFramebuffer();
            try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                     () -> "Geeked Blossom", target.getColorAttachmentView(), OptionalInt.empty(),
                     target.getDepthAttachmentView(), OptionalDouble.empty())) {
                pass.setPipeline(PIPELINE);
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("DynamicTransforms", uniforms);
                pass.setVertexBuffer(0, mesh.points);
                pass.setIndexBuffer(mesh.indices, VertexFormat.IndexType.SHORT);
                pass.drawIndexed(0, 0, mesh.count, 1);
            }
        } finally {
            modelView.popMatrix();
        }
    }
}
