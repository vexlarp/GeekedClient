package org.geek.geeked.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.inspect.InspectAnimations;
import org.geek.geeked.client.inspect.BladeModels;
import org.geek.geeked.client.inspect.BladeView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
abstract class InspectRenderMixin {
   // Keep the normal hand camera, equip timing and render queue. Replace only the sword's draw call.
   @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
   private void geeked$drawBlade(AbstractClientPlayerEntity entity, float delta, float pitch, Hand hand,
                                 float swing, ItemStack stack, float equip, MatrixStack matrices,
                                 OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
      if (!GeekedConfig.inspectAnimations || !(entity instanceof ClientPlayerEntity player)
         || player.isUsingSpyglass() || player.isSpectator()) return;
      float frame = InspectAnimations.frame(player, delta);
      boolean offHand = hand == Hand.OFF_HAND;
      if (offHand) {
         if (!Float.isNaN(frame)) ci.cancel();
         if (ci.isCancelled() || !BladeModels.replaces(stack)) return;
      }
      if (!stack.isIn(ItemTags.SWORDS)) return;
      BladeView.render(player, matrices, queue, light, stack, player.age + delta, frame, equip, offHand);
      ci.cancel();
   }
}
