package org.geek.geeked.mixin;

import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.world.MoonPhase;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.world.dimension.DimensionType.Skybox;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.sky.BlossomSky;
import org.geek.geeked.client.sky.PaintedSky;
import org.geek.geeked.client.sky.SkyStyle;
import org.geek.geeked.client.spotify.SkyLyrics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SkyRendering.class})
public abstract class SkyRenderingMixin {
   @Inject(
      method = {"updateRenderState"},
      at = {@At("TAIL")}
   )
   private void geeked$color(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state, CallbackInfo ci) {
      if (GeekedConfig.atmosphere && state.skybox == Skybox.OVERWORLD) {
         state.skyColor = 0xFF000000 | SkyStyle.current().zenith;
         state.sunriseAndSunsetColor = 0;
      }
   }

   @Inject(
      method = {"renderCelestialBodies"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void geeked$blossomSky(
      MatrixStack matrices, float sunAngle, float moonAngle, float starAngle, MoonPhase moonPhase, float alpha, float starBrightness, CallbackInfo ci
   ) {
      if (GeekedConfig.atmosphere) {
         if (SkyStyle.current() == SkyStyle.BLOSSOM) BlossomSky.render(matrices, alpha);
         else PaintedSky.render(matrices, SkyStyle.current(), alpha);
         SkyLyrics.render();
         ci.cancel();
      }
   }

   // The custom sky cancels the vanilla method, so the tail runs only for vanilla.
   @Inject(method = {"renderCelestialBodies", "renderEndSky"}, at = @At("TAIL"))
   private void geeked$skyLyrics(CallbackInfo ci) {
      SkyLyrics.render();
   }

   @Inject(method = "close", at = @At("TAIL"))
   private void geeked$releaseLyrics(CallbackInfo ci) {
      SkyLyrics.close();
      BlossomSky.close();
      PaintedSky.close();
   }
}
