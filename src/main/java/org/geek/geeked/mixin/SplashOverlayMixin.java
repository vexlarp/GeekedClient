package org.geek.geeked.mixin;

import net.minecraft.util.Util;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import org.geek.geeked.client.GeekedGfx;
import org.geek.geeked.client.load.GeekedLoading;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SplashOverlay.class})
public abstract class SplashOverlayMixin {
   @Shadow
   @Final
   private boolean reloading;
   @Shadow
   private long reloadCompleteTime;
   @Shadow
   private long reloadStartTime;

   @Inject(
      method = {"render"},
      at = {@At("TAIL")}
   )
   private void geeked$render(DrawContext context, int mouseX, int mouseY, float deltaTicks, CallbackInfo ci) {
      long now = Util.getMeasuringTimeMs();
      float done = this.reloadCompleteTime > -1L ? (float)(now - this.reloadCompleteTime) / 1000.0F : -1.0F;
      float start = this.reloadStartTime > -1L ? (float)(now - this.reloadStartTime) / 500.0F : -1.0F;
      float alpha = done >= 1.0F ? 1.0F - GeekedGfx.clamp(done - 1.0F) : (this.reloading ? GeekedGfx.clamp(start) : 1.0F);
      int width = context.getScaledWindowWidth();
      int height = context.getScaledWindowHeight();
      context.createNewRootLayer();
      context.fill(0, 0, width, height, GeekedGfx.withAlpha(-16448248, alpha));
      GeekedLoading.spinner(context, width / 2.0F, height / 2.0F, 18.0F, alpha);
   }
}
