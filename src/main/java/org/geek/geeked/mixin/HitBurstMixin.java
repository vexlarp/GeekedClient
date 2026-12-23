package org.geek.geeked.mixin;

import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import org.geek.geeked.client.HitParticles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
abstract class HitBurstMixin {
   // Filter the visual burst once on the render thread, before spawning individual particles.
   @Inject(method="onParticle",at=@At(value="INVOKE",ordinal=0,
      target="Lnet/minecraft/network/packet/s2c/play/ParticleS2CPacket;getCount()I"),cancellable=true)
   private void geeked$hitBurst(ParticleS2CPacket packet,CallbackInfo ci){
      if(HitParticles.replaces(packet.getParameters()))ci.cancel();
   }
}
