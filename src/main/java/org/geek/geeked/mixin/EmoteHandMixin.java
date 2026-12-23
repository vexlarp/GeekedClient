package org.geek.geeked.mixin;

import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.geek.geeked.client.LimbBend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
abstract class EmoteHandMixin {
   @Inject(method = "setArmAngle(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/util/Arm;Lnet/minecraft/client/util/math/MatrixStack;)V",
      at = @At("RETURN"))
   private void geeked$followHand(PlayerEntityRenderState state, Arm arm, MatrixStack matrices, CallbackInfo ci) {
      PlayerEntityModel model = (PlayerEntityModel)(Object)this;
      LimbBend hinge = ((LimbBend.Joint)(Object)(arm == Arm.RIGHT ? model.rightArm : model.leftArm)).geeked$joint();
      if (hinge != null) hinge.apply(matrices);
   }
}
