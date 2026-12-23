package org.geek.geeked.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.GeekedGfx;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({InGameHud.class})
public abstract class CrosshairMixin {
   @Inject(
      method = {"renderCrosshair"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void geeked$dot(DrawContext context, RenderTickCounter counter, CallbackInfo ci) {
      if (GeekedConfig.dotCrosshair && MinecraftClient.getInstance().options.getPerspective().isFirstPerson()) {
         float x = context.getScaledWindowWidth() / 2.0F;
         float y = context.getScaledWindowHeight() / 2.0F;
         GeekedGfx.circle(context, x, y, 2.5F, -16777216);
         GeekedGfx.circle(context, x, y, 1.5F, -1);
         ci.cancel();
      }
   }
}
