package org.geek.geeked.mixin;

import net.minecraft.client.render.WorldRenderer;
import org.geek.geeked.client.GeekedConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({WorldRenderer.class})
public abstract class WorldRendererMixin {
   @Inject(
      method = {"renderClouds"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void geeked$noClouds(CallbackInfo ci) {
      if (GeekedConfig.atmosphere && GeekedConfig.hideClouds) {
         ci.cancel();
      }
   }
}
