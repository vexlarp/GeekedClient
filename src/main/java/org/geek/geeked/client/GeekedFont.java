package org.geek.geeked.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.font.UploadableGlyph;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;

/** Keep the same glyph layout at every GUI scale and filter its coverage at draw time. */
public final class GeekedFont {
   public static final RenderPipeline GUI = RenderPipelines.register(
      RenderPipeline.builder(RenderPipelines.GUI_TEXT_SNIPPET)
         .withLocation(Identifier.of("geeked", "pipeline/gui_font"))
         .withVertexShader(Identifier.of("geeked", "core/gui_font"))
         .withFragmentShader(Identifier.of("geeked", "core/gui_font"))
         .withSampler("Sampler0")
         .withSampler("Sampler2")
         .build());

   private GeekedFont() {}

   // Extend the quad by a transparent texel so fractional edge coverage is
   // visible. The original glyph metrics still determine advances and wrapping.
   public record PaddedGlyph(UploadableGlyph source) implements UploadableGlyph {
      public int getWidth() { return source.getWidth() + 2; }
      public int getHeight() { return source.getHeight() + 2; }
      public float getOversample() { return source.getOversample(); }
      public float getXMin() { return source.getXMin() - 1f / getOversample(); }
      public float getYMin() { return source.getYMin() - 1f / getOversample(); }
      public boolean hasColor() { return false; }
      public void upload(int x, int y, GpuTexture texture) { source.upload(x + 1, y + 1, texture); }
   }
}
