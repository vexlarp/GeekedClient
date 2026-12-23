package org.geek.geeked.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.client.MinecraftClient;

public final class Cosmetics {
   public static final String[] TRAILS = new String[]{"Note", "Heart", "Flame"};

   public static void init() {
      ClientTickEvents.END_CLIENT_TICK.register(Cosmetics::tick);
      HitParticles.register();
   }

   private static void tick(MinecraftClient client) {
      if (GeekedConfig.trails && client.world != null && client.player != null && !client.isPaused()) {
         boolean moving = client.player.getVelocity().horizontalLengthSquared() > 0.005;
         if (moving && client.player.age % 3 == 0 && !client.player.isInvisible()) {
            SimpleParticleType type = GeekedConfig.trailStyle == 0
               ? ParticleTypes.NOTE
               : (GeekedConfig.trailStyle == 1 ? ParticleTypes.HEART : ParticleTypes.FLAME);
            client.world
               .addParticleClient(type, client.player.getX(), client.player.getY() + 0.15, client.player.getZ(), 0.0, 0.0, 0.0);
         }
      }
   }
}
