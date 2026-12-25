package org.geek.geeked.mixin;

import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.geek.geeked.client.MotionBlur;
import org.geek.geeked.client.clean.CleanHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class MotionBlurMixin {
   @Inject(method = "renderWorld", at = @At("TAIL"))
   private void geeked$motionBlur(RenderTickCounter counter, CallbackInfo info) {
      MotionBlur.render();
   }

   /** Every frame the game draws passes here once, whether or not the HUD is showing, so the counter is the real rate. */
   @Inject(method = "render", at = @At("HEAD"))
   private void geeked$countFrame(RenderTickCounter counter, boolean tick, CallbackInfo info) {
      CleanHud.countFrame();
   }
}
