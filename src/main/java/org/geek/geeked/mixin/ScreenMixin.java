package org.geek.geeked.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.geek.geeked.client.GeekedBackdrop;
import org.geek.geeked.client.load.GeekedLoading;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Screen.class})
public abstract class ScreenMixin {
   @Inject(
      method = {"renderWithTooltip"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void geeked$loading(DrawContext context, int mouseX, int mouseY, float deltaTicks, CallbackInfo ci) {
      Screen self = (Screen)(Object)this;
      if (GeekedLoading.handles(self)) {
         GeekedLoading.render(self, context, mouseX, mouseY, deltaTicks);
         ci.cancel();
      }
   }

   @Inject(
      method = {"renderBackground"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void geeked$renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks, CallbackInfo ci) {
      if (MinecraftClient.getInstance().world == null) {
         GeekedBackdrop.render(context, context.getScaledWindowWidth(), context.getScaledWindowHeight(), 0.0F, 0.0F);
         ci.cancel();
      }
   }
}
