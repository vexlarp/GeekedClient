package org.geek.geeked.mixin;

import java.util.List;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import org.geek.geeked.client.LimbBend;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelPart.class)
abstract class EmoteJointMixin implements LimbBend.Joint {
   @Shadow @Final private List<ModelPart.Cuboid> cuboids;
   @Unique private LimbBend geeked$hinge;

   public void geeked$bend(LimbBend bend) { geeked$hinge = bend; }
   public LimbBend geeked$joint() { return geeked$hinge; }

   // Vanilla reuses these parts between entities. Reset together with the other pose fields.
   @Inject(method = "resetTransform", at = @At("HEAD"))
   private void geeked$reset(CallbackInfo ci) {
      geeked$hinge = null;
   }

   @Inject(method = "renderCuboids", at = @At("HEAD"), cancellable = true)
   private void geeked$renderBend(MatrixStack.Entry entry, VertexConsumer out, int light, int overlay, int color, CallbackInfo ci) {
      if (geeked$hinge == null) return;
      for (ModelPart.Cuboid cube : cuboids) geeked$hinge.draw(cube, entry, out, light, overlay, color);
      ci.cancel();
   }
}
