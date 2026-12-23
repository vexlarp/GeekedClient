package org.geek.geeked.mixin;

import java.util.Map;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.ObjectAllocator;
import net.minecraft.client.render.DefaultFramebufferSet;
import org.geek.geeked.client.MenuConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public abstract class MotionBlurMixin {
   @Unique
   private PostEffectProcessor geeked$active;

   @Unique
   private void geeked$release(PostEffectProcessor next) {
      if (this.geeked$active != null && this.geeked$active != next) {
         Map<Identifier, Framebuffer> buffers = ((PostEffectAccessor)this.geeked$active).geeked$framebuffers();
         buffers.values().forEach(Framebuffer::delete);
         buffers.clear();
      }

      this.geeked$active = next;
   }

   @Inject(
      method = {"renderWorld"},
      at = {@At("TAIL")}
   )
   private void geeked$motionBlur(RenderTickCounter counter, CallbackInfo info) {
      if (!MenuConfig.motionBlur || org.geek.geeked.client.GeekedConfig.streamMode) {
         this.geeked$release(null);
      } else {
         MinecraftClient client = MinecraftClient.getInstance();
         PostEffectProcessor blur = client.getShaderLoader()
            .loadPostEffect(Identifier.of("geeked", "motion_blur_" + MenuConfig.blurStrength), DefaultFramebufferSet.MAIN_ONLY);
         this.geeked$release(blur);
         if (blur != null) {
            blur.render(client.getFramebuffer(), ObjectAllocator.TRIVIAL);
         }
      }
   }
}
