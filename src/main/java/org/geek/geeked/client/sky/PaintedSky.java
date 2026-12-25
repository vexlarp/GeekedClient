package org.geek.geeked.client.sky;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.geek.geeked.client.GeekedConfig;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Every sky but Blossom. The clouds and stars-to-be are painted into one texture the first time a sky shows,
 * so that a frame only reads them back and adds twinkling stars, the sun's edge or the moving aurora.
 */
public final class PaintedSky {
   private static final int SIZE = 2048, LIGHT_SIZE = 1024;
   private static final RenderPipeline BAKE = RenderPipelines.register(
      RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
         .withLocation(Identifier.of("geeked", "pipeline/sky_bake"))
         .withVertexShader("core/screenquad").withFragmentShader(Identifier.of("geeked", "core/sky_bake"))
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withoutBlend().withCull(false)
         .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES).build());
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
         .withLocation(Identifier.of("geeked", "pipeline/skies"))
         .withVertexShader(Identifier.of("geeked", "core/skies")).withFragmentShader(Identifier.of("geeked", "core/skies"))
         .withSampler("Sampler0").withoutBlend().withDepthWrite(false).withCull(false)
         .withVertexFormat(VertexFormats.POSITION, VertexFormat.DrawMode.TRIANGLES).build());
   private static final Matrix4f IDENTITY = new Matrix4f();
   private static GpuTexture picture;
   private static GpuTextureView view;
   private static SkyStyle painted;
   private static GpuBuffer cube;

   private PaintedSky() {}

   public static void render(MatrixStack matrices, SkyStyle style, float alpha) {
      boolean light = GeekedConfig.lightSky();
      // The aurora only needs a pattern to cut its curtains from, and a smaller one is quicker to look through.
      int size = light || style == SkyStyle.AURORA ? LIGHT_SIZE : SIZE;
      if (painted != style || picture == null || picture.getWidth(0) != size) paint(style, size);
      if (cube == null) cube = RenderSystem.getDevice().createBuffer(() -> "Geeked sky cube", GpuBuffer.USAGE_VERTEX, corners());
      var modelView = RenderSystem.getModelViewStack();
      modelView.pushMatrix();
      try {
         modelView.mul(matrices.peek().getPositionMatrix());
         int c = style.horizon;
         var horizon = new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F);
         var uniforms = RenderSystem.getDynamicUniforms().write(modelView, new Vector4f(style.ordinal(), light ? 1 : 0, 0, alpha), horizon, IDENTITY);
         var target = MinecraftClient.getInstance().getFramebuffer();
         try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Geeked sky",
                  target.getColorAttachmentView(), OptionalInt.empty(), target.getDepthAttachmentView(), OptionalDouble.empty())) {
            pass.setPipeline(PIPELINE);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", uniforms);
            // The aurora's pattern repeats. The other skies never read past their rim.
            pass.bindTexture("Sampler0", view, RenderSystem.getSamplerCache().getRepeated(FilterMode.LINEAR));
            pass.setVertexBuffer(0, cube);
            pass.draw(0, 36);
         }
      } finally {
         modelView.popMatrix();
      }
   }

   private static void paint(SkyStyle style, int size) {
      release();
      var device = RenderSystem.getDevice();
      picture = device.createTexture("Geeked sky picture", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING,
         TextureFormat.RGBA8, size, size, 1, 1);
      view = device.createTextureView(picture);
      var uniforms = RenderSystem.getDynamicUniforms().write(IDENTITY, new Vector4f(style.ordinal(), 0, 0, 1), new Vector3f(), IDENTITY);
      try (var pass = device.createCommandEncoder().createRenderPass(() -> "Geeked sky painting", view, OptionalInt.empty())) {
         pass.setPipeline(BAKE);
         RenderSystem.bindDefaultUniforms(pass);
         pass.setUniform("DynamicTransforms", uniforms);
         pass.draw(0, 3);
      }
      painted = style;
   }

   private static java.nio.ByteBuffer corners() {
      var out = java.nio.ByteBuffer.allocateDirect(36 * 12).order(java.nio.ByteOrder.nativeOrder());
      int[][] square = {{-1, -1}, {1, -1}, {1, 1}, {-1, -1}, {1, 1}, {-1, 1}};
      for (int axis = 0; axis < 3; axis++) {
         for (int side = -50; side <= 50; side += 100) {
            for (int[] p : square) {
               float[] v = new float[3];
               v[axis] = side;
               v[(axis + 1) % 3] = p[0] * 50;
               v[(axis + 2) % 3] = p[1] * 50;
               out.putFloat(v[0]).putFloat(v[1]).putFloat(v[2]);
            }
         }
      }
      return out.flip();
   }

   private static void release() {
      painted = null;
      if (picture == null) return;
      view.close();
      picture.close();
      picture = null;
      view = null;
   }

   public static void close() {
      release();
      if (cube != null) cube.close();
      cube = null;
   }
}
