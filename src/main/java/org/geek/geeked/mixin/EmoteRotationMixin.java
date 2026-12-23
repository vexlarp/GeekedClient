package org.geek.geeked.mixin;

import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.geek.geeked.client.Emotes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerEntityRenderer.class})
public abstract class EmoteRotationMixin {
   @Inject(
      method = {"setupTransforms(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;FF)V"},
      at = {@At("RETURN")}
   )
   private void geeked$rotate(PlayerEntityRenderState var1, MatrixStack var2, float var3, float var4, CallbackInfo var5) {
      Emotes.rotate(var2, var1);
   }
}
