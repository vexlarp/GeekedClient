package org.geek.geeked.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.geek.geeked.client.clean.CleanConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Entity.class})
public abstract class OutlineColorMixin {
   @Inject(method = {"getTeamColorValue"}, at = {@At("RETURN")}, cancellable = true, require = 0)
   private void geeked$color(CallbackInfoReturnable<Integer> cir) {
      MinecraftClient c = MinecraftClient.getInstance();
      if (CleanConfig.selfOutline && c.player != null && (Object)this == c.player) {
         cir.setReturnValue(CleanConfig.outlineRgb);
      }
   }
}
