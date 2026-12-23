package org.geek.geeked.mixin;

import net.minecraft.client.particle.ParticleManager;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleEffect;
import org.geek.geeked.client.HitParticles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleManager.class)
abstract class HitEmitterMixin {
   // Both the local player and remote entity animations call this overload.
   // Direct crit sprites from flying arrows are intentionally unaffected.
   @Inject(method="addEmitter(Lnet/minecraft/entity/Entity;Lnet/minecraft/particle/ParticleEffect;)V",
           at=@At("HEAD"),cancellable=true)
   private void geeked$hitEmitter(Entity entity,ParticleEffect effect,CallbackInfo ci){
      if(HitParticles.replaces(effect))ci.cancel();
   }
}
