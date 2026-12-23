package org.geek.geeked.mixin;

import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import org.geek.geeked.client.inspect.InspectAnimations;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
abstract class InspectKeyMixin {
   @Shadow @Final private MinecraftClient client;

   // Intercept the press before vanilla queues a swap. Leave GUI bindings and releases alone.
   @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
   private void geeked$inspect(long window, int action, KeyInput input, CallbackInfo ci) {
      if (window == client.getWindow().getHandle() && InspectAnimations.key(client, action, input)) ci.cancel();
   }
}
