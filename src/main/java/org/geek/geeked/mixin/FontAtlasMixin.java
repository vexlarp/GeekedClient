package org.geek.geeked.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.font.GlyphAtlasTexture;
import net.minecraft.client.font.TextRenderLayerSet;
import net.minecraft.client.font.UploadableGlyph;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import org.geek.geeked.client.GeekedFont;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

@Mixin(GlyphAtlasTexture.class)
abstract class FontAtlasMixin extends AbstractTexture {
   @Unique private boolean geeked$filtered;

   @Inject(method = "<init>", at = @At("RETURN"))
   private void geeked$clearPadding(Supplier<String> name, TextRenderLayerSet layers, boolean color, CallbackInfo ci) {
      geeked$filtered = !color && layers.guiPipeline() == GeekedFont.GUI;
      if (!geeked$filtered) return;
      // Unused atlas pixels can contain stale GPU data, especially after a reload.
      var texture = getGlTexture();
      try (var blank = new NativeImage(NativeImage.Format.LUMINANCE, texture.getWidth(0), texture.getHeight(0), true)) {
         RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, blank);
      }
   }

   @ModifyVariable(method = "bake", at = @At("HEAD"), argsOnly = true)
   private UploadableGlyph geeked$padLetter(UploadableGlyph glyph) {
      if (!geeked$filtered || glyph.hasColor() || glyph.getOversample() <= 1) return glyph;
      var texture = getGlTexture();
      if (glyph.getWidth() + 2 > texture.getWidth(0) || glyph.getHeight() + 2 > texture.getHeight(0)) return glyph;
      return new GeekedFont.PaddedGlyph(glyph);
   }
}
