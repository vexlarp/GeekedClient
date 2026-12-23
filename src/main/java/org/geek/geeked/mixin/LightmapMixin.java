package org.geek.geeked.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.render.LightmapTextureManager;
import org.geek.geeked.client.MenuConfig;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LightmapTextureManager.class})
public abstract class LightmapMixin {
   @Shadow
   @Final
   private GpuTexture glTexture;

   @Inject(
      method = {"update"},
      at = {@At("TAIL")}
   )
   private void geeked$fullbright(float tickProgress, CallbackInfo ci) {
      if (MenuConfig.fullbright) {
         RenderSystem.getDevice().createCommandEncoder().clearColorTexture(this.glTexture, -1);
      }
   }
}
