package org.geek.geeked.mixin;

import net.minecraft.client.font.TextRenderLayerSet;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.util.Identifier;
import org.geek.geeked.client.GeekedFont;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TextRenderLayerSet.class)
abstract class FontLayerMixin {
   // A texture is named <font id>/<atlas index>. Only change the GUI pass of
   // grayscale glyphs. Colour bitmaps, sprites and world labels keep their layers.
   @Inject(method = "ofIntensity", at = @At("RETURN"), cancellable = true)
   private static void geeked$filterText(Identifier atlas, CallbackInfoReturnable<TextRenderLayerSet> ci) {
      boolean vanilla = atlas.getNamespace().equals("minecraft") && atlas.getPath().startsWith("default/");
      if (!vanilla && !atlas.getNamespace().equals("geeked")) return;
      TextRenderLayerSet layers = ci.getReturnValue();
      if (layers.guiPipeline() == RenderPipelines.GUI_TEXT_INTENSITY) {
         ci.setReturnValue(new TextRenderLayerSet(layers.normal(), layers.seeThrough(),
            layers.polygonOffset(), GeekedFont.GUI));
      }
   }
}
