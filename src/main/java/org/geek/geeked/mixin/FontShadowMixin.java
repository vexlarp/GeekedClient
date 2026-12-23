package org.geek.geeked.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.BakedGlyphImpl;
import net.minecraft.client.font.TextRenderLayerSet;
import net.minecraft.text.Style;
import org.geek.geeked.client.GeekedFont;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BakedGlyphImpl.class)
abstract class FontShadowMixin {
   @Shadow @Final private TextRenderLayerSet textRenderLayers;

   // The default diagonal offset is in GUI units. A large GUI scale otherwise
   // draws a second, grey silhouette several physical pixels away from the ink.
   @ModifyExpressionValue(
      method = "draw(Lnet/minecraft/client/font/BakedGlyphImpl$BakedGlyphRect;Lorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumer;IZ)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/BakedGlyphImpl$BakedGlyphRect;shadowOffset()F"))
   private float geeked$shadowDistance(float offset, @Local(argsOnly = true) boolean gui,
                                        @Local(argsOnly = true) Matrix4f pose, @Local Style style) {
      if (!gui || textRenderLayers.guiPipeline() != GeekedFont.GUI || style.getShadowColor() != null) return offset;
      float scale = MinecraftClient.getInstance().getWindow().getScaleFactor() * Math.abs(pose.m11());
      return Math.min(offset, 1.0F / Math.max(1.0F, scale));
   }

   @ModifyExpressionValue(
      method = "draw(Lnet/minecraft/client/font/BakedGlyphImpl$BakedGlyphRect;Lorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumer;IZ)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/font/BakedGlyphImpl$BakedGlyphRect;shadowColor()I"))
   private int geeked$shadowColor(int color, @Local(argsOnly = true) boolean gui, @Local Style style) {
      if (!gui || textRenderLayers.guiPipeline() != GeekedFont.GUI || style.getShadowColor() != null) return color;
      return Math.round((color >>> 24) * 0.72F) << 24;
   }
}
