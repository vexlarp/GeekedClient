package org.geek.geeked.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.geek.geeked.client.inspect.BladeModels;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Third person and the inventory: your own swords match the blade you see in first person. */
@Mixin(HeldItemFeatureRenderer.class)
abstract class HeldBladeMixin {
   @WrapOperation(method = "renderItem", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/render/item/ItemRenderState;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;III)V"))
   private void geeked$drawBlade(ItemRenderState item, MatrixStack matrices, OrderedRenderCommandQueue queue,
                                  int light, int overlay, int outline, Operation<Void> original,
                                  ArmedEntityRenderState entity, ItemRenderState itemState, ItemStack stack, Arm arm) {
      var player = MinecraftClient.getInstance().player;
      if (player != null && entity instanceof PlayerEntityRenderState state && state.id == player.getId()
         && BladeModels.replaces(stack)) {
         BladeModels.submitInHand(matrices, queue, stack, light, outline);
         return;
      }
      original.call(item, matrices, queue, light, overlay, outline);
   }
}
