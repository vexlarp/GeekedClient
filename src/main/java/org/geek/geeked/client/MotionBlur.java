package org.geek.geeked.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Lays the last frame faintly over this one: a single blended pass, then a copy to keep for the next frame. */
public final class MotionBlur {
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
         .withLocation(Identifier.of("geeked", "pipeline/motion_blur"))
         .withVertexShader("core/screenquad").withFragmentShader(Identifier.of("geeked", "core/motion_blur"))
         .withSampler("InSampler").withDepthWrite(false)
         .withDepthTestFunction(com.mojang.blaze3d.platform.DepthTestFunction.NO_DEPTH_TEST)
         .withBlend(new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE))
         .withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES).build());
   private static GpuTexture last;
   private static GpuTextureView view;

   private MotionBlur() {}

   public static void render() {
      if (!MenuConfig.motionBlur || GeekedConfig.streamMode) {
         close();
         return;
      }
      var target = MinecraftClient.getInstance().getFramebuffer();
      var frame = target.getColorAttachment();
      int width = frame.getWidth(0), height = frame.getHeight(0);
      var device = RenderSystem.getDevice();
      if (last != null && (last.getWidth(0) != width || last.getHeight(0) != height)) close();
      if (last == null) {
         last = device.createTexture("Geeked last frame", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8, width, height, 1, 1);
         view = device.createTextureView(last);
      } else {
         var strength = RenderSystem.getDynamicUniforms().write(new Matrix4f(), new Vector4f(1, 1, 1, .09F * MenuConfig.blurStrength), new Vector3f(), new Matrix4f());
         try (var pass = device.createCommandEncoder().createRenderPass(() -> "Geeked motion blur", target.getColorAttachmentView(), OptionalInt.empty())) {
            pass.setPipeline(PIPELINE);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", strength);
            pass.bindTexture("InSampler", view, RenderSystem.getSamplerCache().get(FilterMode.NEAREST));
            pass.draw(0, 3);
         }
      }
      device.createCommandEncoder().copyTextureToTexture(frame, last, 0, 0, 0, 0, 0, width, height);
   }

   private static void close() {
      if (last == null) return;
      view.close();
      last.close();
      view = null;
      last = null;
   }
}
