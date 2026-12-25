package org.geek.geeked.mixin;

import net.minecraft.world.World;
import net.minecraft.client.render.Camera;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.render.fog.FogRenderer;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.sky.SkyStyle;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({FogRenderer.class})
public abstract class FogRendererMixin {
   @Inject(
      method = {"getFogColor"},
      at = {@At("RETURN")}
   )
   private void geeked$horizon(
      Camera camera, float tickProgress, ClientWorld world, int viewDistance, float skyDarkness, CallbackInfoReturnable<Vector4f> cir
   ) {
      if (GeekedConfig.atmosphere
         && GeekedConfig.purpleFog
         && world.getRegistryKey() == World.OVERWORLD
         && camera.getSubmersionType() == CameraSubmersionType.NONE
         // Blindness and Darkness must stay dark.
         && !(camera.getFocusedEntity() instanceof net.minecraft.entity.LivingEntity seen
            && (seen.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS)
               || seen.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.DARKNESS)))) {
         int c = SkyStyle.current().horizon;
         ((Vector4f)cir.getReturnValue())
            .lerp(new Vector4f((c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F, ((Vector4f)cir.getReturnValue()).w), 0.9F);
      }
   }
}
