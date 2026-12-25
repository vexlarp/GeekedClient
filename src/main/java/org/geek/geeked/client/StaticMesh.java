package org.geek.geeked.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.render.RenderSetup;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

/** A shape that is sent to the graphics card once. A frame only says where to draw it. */
public final class StaticMesh {
   private final int count;
   private ByteBuffer points, corners;
   private GpuBuffer pointsBuffer, cornersBuffer;

   /** Takes over both buffers, which come from {@link MemoryUtil}. Corners are shorts, three to a triangle. */
   public StaticMesh(ByteBuffer points, ByteBuffer corners) {
      this.points = points;
      this.corners = corners;
      count = corners.remaining() / 2;
   }

   private void upload() {
      pointsBuffer = RenderSystem.getDevice().createBuffer(() -> "Geeked mesh", GpuBuffer.USAGE_VERTEX, points);
      cornersBuffer = RenderSystem.getDevice().createBuffer(() -> "Geeked mesh corners", GpuBuffer.USAGE_INDEX, corners);
      free();
   }

   /** For a mesh that will not be drawn after all. */
   public void free() {
      MemoryUtil.memFree(points);
      MemoryUtil.memFree(corners);
      points = corners = null;
   }

   /** Draws where the world, or the menu that asked, is being drawn. */
   public void draw(RenderPipeline pipeline, RenderSetup look, Vector4f colour, Vector3f offset, Matrix4f matrix) {
      draw(pipeline, look, null, RenderSystem.getModelViewMatrix(), colour, offset, matrix);
   }

   /** What a render layer does with its buffer, but with one that is already on the graphics card. */
   public void draw(RenderPipeline pipeline, RenderSetup look, Framebuffer only, Matrix4f view, Vector4f colour, Vector3f offset, Matrix4f matrix) {
      if (pointsBuffer == null) upload();
      var uniforms = RenderSystem.getDynamicUniforms().write(view, colour, offset, matrix);
      var textures = look.resolveTextures();
      var target = only == null ? MinecraftClient.getInstance().getFramebuffer() : only;
      var onto = only == null && RenderSystem.outputColorTextureOverride != null ? RenderSystem.outputColorTextureOverride : target.getColorAttachmentView();
      var depth = only == null && RenderSystem.outputDepthTextureOverride != null ? RenderSystem.outputDepthTextureOverride
         : target.useDepthAttachment ? target.getDepthAttachmentView() : null;
      try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Geeked mesh", onto, OptionalInt.empty(), depth, OptionalDouble.empty())) {
         pass.setPipeline(pipeline);
         var scissor = RenderSystem.getScissorStateForRenderTypeDraws();
         if (scissor.isEnabled()) pass.enableScissor(scissor.getX(), scissor.getY(), scissor.getWidth(), scissor.getHeight());
         RenderSystem.bindDefaultUniforms(pass);
         pass.setUniform("DynamicTransforms", uniforms);
         textures.forEach((name, texture) -> pass.bindTexture(name, texture.textureView(), texture.sampler()));
         pass.setVertexBuffer(0, pointsBuffer);
         pass.setIndexBuffer(cornersBuffer, VertexFormat.IndexType.SHORT);
         pass.drawIndexed(0, 0, count, 1);
      }
   }
}
