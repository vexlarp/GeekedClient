package org.geek.geeked.mixin;

import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import org.geek.geeked.client.Emotes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BipedEntityModel.class})
public abstract class EmotePoseMixin {
   @Inject(
      method = {"setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V"},
      at = {@At("RETURN")}
   )
   private void geeked$pose(BipedEntityRenderState var1, CallbackInfo var2) {
      if (var1 instanceof PlayerEntityRenderState var3) {
         Emotes.pose((BipedEntityModel<?>)(Object)this, var3);
      }
   }
}
