package org.geek.geeked.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.geek.geeked.client.clean.CleanConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Own character only, third person only. Other players are deliberately not outlined (see-through ESP). */
@Mixin({MinecraftClient.class})
public abstract class OutlineMixin {
   @Inject(method = {"hasOutline"}, at = {@At("HEAD")}, cancellable = true, require = 0)
   private void geeked$outline(Entity entity, CallbackInfoReturnable<Boolean> cir) {
      if (geeked$wants(entity)) {
         cir.setReturnValue(true);
      }
   }

   private static boolean geeked$wants(Entity entity) {
      MinecraftClient c = MinecraftClient.getInstance();
      return CleanConfig.selfOutline && c.player != null && entity == c.player && !c.options.getPerspective().isFirstPerson();
   }
}
